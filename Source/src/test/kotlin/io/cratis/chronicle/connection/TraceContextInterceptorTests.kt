// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import io.cratis.chronicle.diagnostics.ChronicleTraces
import io.grpc.CallOptions
import io.grpc.Channel
import io.grpc.ClientCall
import io.grpc.ClientInterceptors
import io.grpc.Metadata
import io.grpc.MethodDescriptor
import io.opentelemetry.api.baggage.Baggage
import io.opentelemetry.api.baggage.propagation.W3CBaggagePropagator
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator
import io.opentelemetry.context.Context
import io.opentelemetry.context.propagation.ContextPropagators
import io.opentelemetry.context.propagation.TextMapPropagator
import io.opentelemetry.api.trace.Span
import io.opentelemetry.sdk.OpenTelemetrySdk
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter
import io.opentelemetry.sdk.trace.SdkTracerProvider
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.UUID

/** Every call made inside a span tells the kernel which span it is, whatever shape the call has. */
class TraceContextInterceptorTests {

    private val propagators = ContextPropagators.create(
        TextMapPropagator.composite(W3CTraceContextPropagator.getInstance(), W3CBaggagePropagator.getInstance())
    )
    private val traceparent = Metadata.Key.of("traceparent", Metadata.ASCII_STRING_MARSHALLER)
    private val baggage = Metadata.Key.of("baggage", Metadata.ASCII_STRING_MARSHALLER)
    private val authorization = Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER)
    private val sdk = OpenTelemetrySdk.builder().setTracerProvider(SdkTracerProvider.builder().addSpanProcessor(SimpleSpanProcessor.create(InMemorySpanExporter.create())).build()).build()
    private val traces = ChronicleTraces(sdk)

    private val marshaller = object : MethodDescriptor.Marshaller<String> {
        override fun stream(value: String): InputStream = ByteArrayInputStream(value.toByteArray())
        override fun parse(stream: InputStream): String = String(stream.readAllBytes())
    }

    private fun descriptor(type: MethodDescriptor.MethodType): MethodDescriptor<String, String> =
        MethodDescriptor.newBuilder(marshaller, marshaller)
            .setType(type)
            .setFullMethodName(MethodDescriptor.generateFullMethodName("svc", "method"))
            .build()

    /** A channel whose calls record the metadata they were started with. */
    private class RecordingChannel : Channel() {
        val started = mutableListOf<Metadata>()

        override fun <ReqT, RespT> newCall(method: MethodDescriptor<ReqT, RespT>, callOptions: CallOptions): ClientCall<ReqT, RespT> =
            object : ClientCall<ReqT, RespT>() {
                override fun start(responseListener: Listener<RespT>, headers: Metadata) { started += headers }
                override fun request(numMessages: Int) = Unit
                override fun cancel(message: String?, cause: Throwable?) = Unit
                override fun halfClose() = Unit
                override fun sendMessage(message: ReqT) = Unit
            }

        override fun authority(): String = "test"
    }

    private fun call(channel: RecordingChannel, type: MethodDescriptor.MethodType, headers: Metadata = Metadata(), vararg interceptors: io.grpc.ClientInterceptor) {
        val intercepted = ClientInterceptors.intercept(channel, *interceptors, TraceContextInterceptor { propagators })
        intercepted.newCall(descriptor(type), CallOptions.DEFAULT).start(object : ClientCall.Listener<String>() {}, headers)
    }

    private fun withBaggage(entries: Map<String, String>, block: () -> Unit) {
        val builder = Baggage.builder()
        entries.forEach { (k, v) -> builder.put(k, v) }
        builder.build().makeCurrent().use { block() }
    }

    @ParameterizedTest
    @EnumSource(value = MethodDescriptor.MethodType::class, names = ["UNARY", "SERVER_STREAMING", "BIDI_STREAMING"])
    fun `a call made inside a span carries that span`(type: MethodDescriptor.MethodType) = runBlocking {
        val channel = RecordingChannel()
        traces.span("work") {
            call(channel, type)
            val current = Span.current().spanContext
            val sent = channel.started.single().get(traceparent)!!
            assertTrue(sent.contains(current.traceId) && sent.contains(current.spanId))
        }
    }

    @Test
    fun `the token is kept and a stale context is replaced`() = runBlocking {
        val channel = RecordingChannel()
        val stale = Metadata().apply {
            put(traceparent, "00-00000000000000000000000000000001-0000000000000002-01")
            put(baggage, "stale=1")
        }
        val bearer = BearerTokenInterceptor(object : ITokenProvider { override suspend fun getAccessToken(): String = "abc" })
        traces.span("work") { call(channel, MethodDescriptor.MethodType.UNARY, stale, bearer) }

        val headers = channel.started.single()
        assertEquals("Bearer abc", headers.get(authorization))
        assertEquals(1, headers.getAll(traceparent)!!.count())
        assertTrue(headers.getAll(traceparent)!!.none { it.contains("000000000000000000000000000001") })
        assertNull(headers.get(baggage))
    }

    @Test
    fun `only the correlation id leaves as baggage`() = runBlocking {
        val channel = RecordingChannel()
        val correlation = UUID.randomUUID().toString()
        withBaggage(mapOf("cratis.correlation_id" to correlation, "tenant" to "x")) {
            call(channel, MethodDescriptor.MethodType.UNARY)
        }

        assertEquals("cratis.correlation_id=$correlation", channel.started.single().get(baggage))
    }

    @Test
    fun `a correlation id that is not a uuid is not sent`() = runBlocking {
        val channel = RecordingChannel()
        withBaggage(mapOf("cratis.correlation_id" to "not-a-uuid")) { call(channel, MethodDescriptor.MethodType.UNARY) }

        assertNull(channel.started.single().get(baggage))
    }

    @Test
    fun `no span means no traceparent`() {
        val channel = RecordingChannel()
        Context.root().makeCurrent().use { call(channel, MethodDescriptor.MethodType.UNARY) }

        assertNull(channel.started.single().get(traceparent))
    }

    @Test
    fun `the span is still the one propagated after the caller suspended`() = runBlocking {
        val channel = RecordingChannel()
        withContext(Dispatchers.Default) {
            traces.span("work") {
                delay(20)
                call(channel, MethodDescriptor.MethodType.UNARY)
                assertTrue(channel.started.single().get(traceparent)!!.contains(Span.current().spanContext.spanId))
            }
        }
    }

    @Test
    fun `a connection puts both the token and the trace context on its channel`() {
        val connection = ChronicleConnection(ChronicleConnectionString.parse("chronicle://localhost:35000?disableTls=true"))
        val interceptors = connection.interceptorsFor(ChronicleServerAddress("localhost", 35000))

        assertTrue(interceptors.any { it is BearerTokenInterceptor })
        assertTrue(interceptors.any { it is TraceContextInterceptor })
    }
}
