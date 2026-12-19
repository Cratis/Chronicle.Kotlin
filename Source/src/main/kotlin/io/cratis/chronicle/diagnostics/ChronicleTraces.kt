// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import io.opentelemetry.api.GlobalOpenTelemetry
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.api.baggage.Baggage
import io.opentelemetry.api.trace.Span
import io.opentelemetry.api.trace.Tracer
import io.opentelemetry.context.Context
import kotlinx.coroutines.withContext
import java.lang.reflect.InvocationTargetException
import kotlin.coroutines.cancellation.CancellationException

/**
 * The spans the client produces, so Chronicle work shows up in an application's traces.
 *
 * Appending an event, observing one in a reactor, folding one in a reducer - each becomes a span
 * with the identifiers you would otherwise have to correlate by hand: which event type, which
 * observer, which position in the sequence. Spans follow the Cratis OpenTelemetry convention; the
 * names are on [WellKnownTelemetryNames].
 *
 * Nothing has to be turned on. The client depends on the OpenTelemetry *API*, which no-ops until an
 * application registers an SDK, so an application that does not instrument pays a virtual call and
 * nothing else. One that does gets Chronicle spans nested under whatever span it was already in.
 *
 * @param openTelemetry Where the tracer comes from. Defaults to whatever the application registered
 *   globally, resolved on first use rather than at construction so that a client built before the
 *   SDK is installed still ends up with the real one.
 */
class ChronicleTraces(private val openTelemetry: OpenTelemetry? = null) {

    @Volatile
    private var resolved: Tracer? = null

    // Never GlobalOpenTelemetry.get(): it installs a no-op global when none is set, and a later set() would then throw.
    // Until the application registers one, ask each time, so a client used early still ends up with the real SDK.
    private fun tracer(): Tracer {
        resolved?.let { return it }
        val source = openTelemetry ?: GlobalOpenTelemetry.getOrNoop()
        val builder = source.tracerBuilder(WellKnownTelemetryNames.SCOPE)
        ClientVersion.value?.let { builder.setInstrumentationVersion(it) }
        val tracer = builder.build()
        if (openTelemetry != null || GlobalOpenTelemetry.isSet()) resolved = tracer
        return tracer
    }

    /**
     * Runs [block] inside a span named [name].
     *
     * The span is closed whether [block] returns or throws, and a throw is recorded on it by its type
     * only - a failed append or a reactor that blew up is exactly what someone reading a trace is
     * looking for, but what the exception said may carry data.
     *
     * The span is made current for the duration, on whatever thread the coroutine runs on, so anything
     * [block] does that is itself instrumented - an HTTP call out of a reactor, say - nests underneath
     * rather than floating at the root.
     */
    suspend fun <T> span(name: String, attributes: Attributes = Attributes.empty(), block: suspend () -> T): T {
        val parent = Context.current()
        val span = tracer().spanBuilder(name)
            .setParent(parent)
            .setSpanKind(SpanKind.INTERNAL)
            .setAllAttributes(attributes)
            .startSpan()
        return run(span, parent, null, { false }, block)
    }

    internal suspend fun <T> operation(
        operation: ChronicleOperation,
        attributes: Attributes,
        correlationId: String? = null,
        rejected: (T) -> Boolean = { false },
        block: suspend () -> T
    ): T {
        var parent = if (operation.kind == SpanKind.CONSUMER) Context.root() else Context.current()
        if (correlationId != null) {
            parent = parent.with(Baggage.fromContext(parent).toBuilder().put(WellKnownTelemetryNames.CORRELATION_ID, correlationId).build())
        }
        val builder = tracer().spanBuilder(operation.spanName)
            .setParent(parent)
            .setSpanKind(operation.kind)
            .setAllAttributes(attributes)
        if (correlationId != null) builder.setAttribute(WellKnownTelemetryNames.CORRELATION_ID, correlationId)
        return run(builder.startSpan(), parent, operation.outcomeKey, rejected, block)
    }

    private suspend fun <T> run(span: Span, parent: Context, outcomeKey: String?, rejected: (T) -> Boolean, block: suspend () -> T): T {
        var outcome = "success"
        try {
            val result = withContext(OpenTelemetryContextElement(parent.with(span))) { block() }
            if (rejected(result)) {
                outcome = "rejected"
                span.setStatus(StatusCode.ERROR)
                span.setAttribute(WellKnownTelemetryNames.ERROR_TYPE, "rejected")
            }
            return result
        } catch (e: CancellationException) {
            outcome = "cancelled"
            throw e
        } catch (e: Throwable) {
            outcome = "error"
            val type = ((e as? InvocationTargetException)?.targetException ?: e).javaClass.name
            span.setStatus(StatusCode.ERROR)
            span.setAttribute(WellKnownTelemetryNames.ERROR_TYPE, type)
            span.addEvent(WellKnownTelemetryNames.EXCEPTION_EVENT, Attributes.of(AttributeKey.stringKey(WellKnownTelemetryNames.EXCEPTION_TYPE), type))
            throw e
        } finally {
            if (outcomeKey != null) span.setAttribute(outcomeKey, outcome)
            span.addEvent(WellKnownTelemetryNames.OUTCOME_EVENT, Attributes.of(AttributeKey.stringKey("outcome"), outcome))
            span.end()
        }
    }

    /** Whether anything is actually recording, so callers can skip building attributes for nothing. */
    val isRecording: Boolean get() = Span.fromContext(Context.current()).isRecording

    companion object {
        /** The instrumentation scope every Chronicle span was reported under before the Cratis convention. */
        @Deprecated("Spans are reported under WellKnownTelemetryNames.SCOPE.", ReplaceWith("WellKnownTelemetryNames.SCOPE"), DeprecationLevel.WARNING)
        const val INSTRUMENTATION_NAME: String = "io.cratis.chronicle"

        /** The event type being appended or observed. */
        @Deprecated("Use WellKnownTelemetryNames.EVENT_TYPE_ID; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val EVENT_TYPE: AttributeKey<String> = AttributeKey.stringKey("chronicle.event_type")

        /** The event source the event belongs to. */
        @Deprecated("No longer recorded; correlate by WellKnownTelemetryNames.CORRELATION_ID.", level = DeprecationLevel.WARNING)
        val EVENT_SOURCE_ID: AttributeKey<String> = AttributeKey.stringKey("chronicle.event_source_id")

        /** The event sequence being appended to or observed. */
        @Deprecated("Use WellKnownTelemetryNames.EVENT_SEQUENCE_ID; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val EVENT_SEQUENCE_ID: AttributeKey<String> = AttributeKey.stringKey("chronicle.event_sequence_id")

        /** The event store the work belongs to. */
        @Deprecated("Use WellKnownTelemetryNames.EVENT_STORE; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val EVENT_STORE: AttributeKey<String> = AttributeKey.stringKey("chronicle.event_store")

        /** The namespace within the event store. */
        @Deprecated("Use WellKnownTelemetryNames.NAMESPACE; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val NAMESPACE: AttributeKey<String> = AttributeKey.stringKey("chronicle.namespace")

        /** The observer handling the event. */
        @Deprecated("Use WellKnownTelemetryNames.OBSERVER_ID; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val OBSERVER_ID: AttributeKey<String> = AttributeKey.stringKey("chronicle.observer_id")

        /** The position of the event in its sequence. */
        @Deprecated("Use WellKnownTelemetryNames.SEQUENCE_NUMBER; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val SEQUENCE_NUMBER: AttributeKey<Long> = AttributeKey.longKey("chronicle.sequence_number")

        /** How many events a batch carries. */
        @Deprecated("Use WellKnownTelemetryNames.EVENT_COUNT; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val EVENT_COUNT: AttributeKey<Long> = AttributeKey.longKey("chronicle.event_count")

        /** Whether the event arrived as part of a replay. */
        @Deprecated("Use WellKnownTelemetryNames.REPLAY; removed in the next minor release.", level = DeprecationLevel.WARNING)
        val IS_REPLAY: AttributeKey<Boolean> = AttributeKey.booleanKey("chronicle.is_replay")

        /** Spans produced when nothing was configured, which is every client that never asked. */
        val default: ChronicleTraces = ChronicleTraces()
    }
}
