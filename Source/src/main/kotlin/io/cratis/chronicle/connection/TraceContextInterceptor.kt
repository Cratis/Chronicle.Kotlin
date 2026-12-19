// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import io.cratis.chronicle.diagnostics.WellKnownTelemetryNames
import io.grpc.CallOptions
import io.grpc.Channel
import io.grpc.ClientCall
import io.grpc.ClientInterceptor
import io.grpc.ForwardingClientCall
import io.grpc.Metadata
import io.grpc.MethodDescriptor
import io.opentelemetry.api.baggage.Baggage
import io.opentelemetry.context.Context
import io.opentelemetry.context.propagation.ContextPropagators
import io.opentelemetry.context.propagation.TextMapSetter
import java.util.UUID

/**
 * Carries the caller's trace context on every outgoing call, so the kernel's spans join the caller's trace.
 *
 * Whatever baggage the caller has stays in the process: only the correlation id leaves, and only when it
 * is a valid UUID. The `authorization` header is never touched.
 */
internal class TraceContextInterceptor(private val propagators: () -> ContextPropagators) : ClientInterceptor {
    override fun <ReqT, RespT> interceptCall(
        method: MethodDescriptor<ReqT, RespT>,
        callOptions: CallOptions,
        next: Channel
    ): ClientCall<ReqT, RespT> {
        // Taken here, in the calling coroutine, and not in start(), which may run elsewhere.
        val outgoing = outgoingContext(Context.current())
        val call = next.newCall(method, callOptions)
        return object : ForwardingClientCall.SimpleForwardingClientCall<ReqT, RespT>(call) {
            override fun start(responseListener: Listener<RespT>, headers: Metadata) {
                carriedHeaders.forEach { headers.removeAll(it) }
                propagators().textMapPropagator.inject(outgoing, headers, setter)
                super.start(responseListener, headers)
            }
        }
    }

    private fun outgoingContext(current: Context): Context {
        val correlation = Baggage.fromContext(current).getEntryValue(WellKnownTelemetryNames.CORRELATION_ID)
            ?.takeIf { isUuid(it) }
        val baggage = Baggage.builder().apply {
            if (correlation != null) put(WellKnownTelemetryNames.CORRELATION_ID, correlation)
        }.build()
        return current.with(baggage)
    }

    private fun isUuid(value: String): Boolean = try {
        UUID.fromString(value)
        true
    } catch (_: IllegalArgumentException) {
        false
    }

    private companion object {
        val carriedHeaders = listOf("traceparent", "tracestate", "baggage")
            .map { Metadata.Key.of(it, Metadata.ASCII_STRING_MARSHALLER) }

        val setter = TextMapSetter<Metadata> { headers, key, value ->
            if (headers != null) headers.put(Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER), value)
        }
    }
}
