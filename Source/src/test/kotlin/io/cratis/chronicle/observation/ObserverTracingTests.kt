// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

import io.cratis.chronicle.diagnostics.ChronicleTraces
import io.cratis.chronicle.diagnostics.WellKnownTelemetryNames
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.observation.Batches.event
import io.cratis.chronicle.observation.Batches.page
import io.cratis.chronicle.observation.Batches.partition
import io.mockk.mockk
import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.sdk.OpenTelemetrySdk
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter
import io.opentelemetry.sdk.trace.SdkTracerProvider
import io.opentelemetry.sdk.trace.data.SpanData
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

/** What a reactor or reducer handling shows up as in a trace: a consumer span of its own, naming no event source. */
class ObserverTracingTests {
    class PerEventReactor {
        suspend fun opened(@Suppress("UNUSED_PARAMETER") event: AccountOpened) = Unit
    }

    class FailingReactor {
        suspend fun opened(@Suppress("UNUSED_PARAMETER") event: AccountOpened): Unit = throw IllegalStateException("secret evt-42")
    }

    class BatchReactor {
        @Observes(MoneyDeposited::class)
        suspend fun deposited(@Suppress("UNUSED_PARAMETER") batch: EventBatch) = Unit
    }

    class PerEventReducer {
        suspend fun opened(event: AccountOpened, @Suppress("UNUSED_PARAMETER") current: AccountBalance?): AccountBalance =
            AccountBalance(event.owner, 0)
    }

    class BatchReducer {
        @Observes(MoneyDeposited::class)
        suspend fun deposited(@Suppress("UNUSED_PARAMETER") batch: EventBatch, current: AccountBalance?): AccountBalance =
            current ?: AccountBalance("x", 0)
    }

    enum class Handling(val spanName: String, val observerType: String, val batch: Boolean) {
        REACTOR_EVENT(WellKnownTelemetryNames.REACTOR_HANDLE, "reactor", false),
        REACTOR_BATCH(WellKnownTelemetryNames.REACTOR_HANDLE, "reactor", true),
        REDUCER_EVENT(WellKnownTelemetryNames.REDUCER_HANDLE, "reducer", false),
        REDUCER_BATCH(WellKnownTelemetryNames.REDUCER_HANDLE, "reducer", true)
    }

    private lateinit var exported: InMemorySpanExporter
    private lateinit var traces: ChronicleTraces

    @BeforeEach
    fun establish() {
        exported = InMemorySpanExporter.create()
        traces = ChronicleTraces(
            OpenTelemetrySdk.builder()
                .setTracerProvider(SdkTracerProvider.builder().addSpanProcessor(SimpleSpanProcessor.create(exported)).build())
                .build()
        )
    }

    private fun reactor(instance: Any) = ReactorEventDispatch(
        ReactorRegistration.from(instance::class),
        instance,
        ReactorMiddlewares.none,
        ReactorMethodArguments.contextOnly,
        ReactorSideEffects(mockk<IEventLog>()),
        traces = traces,
        delivery = ObserverDelivery.none
    )

    private fun reducer(instance: Any): ReducerEventDispatch {
        val registration = ReducerRegistration.from(instance::class)
        return ReducerEventDispatch(registration, ReducerFold(registration, instance, traces), ObserverDelivery.none)
    }

    private fun run(handling: Handling) = runBlocking {
        val opened = page(partition("a", event(1, "a", AccountOpened("ann"))))
        val deposited = page(partition("a", event(1, "a", MoneyDeposited(1))))
        when (handling) {
            Handling.REACTOR_EVENT -> reactor(PerEventReactor()).observe(opened, Batches.contextFor(opened))
            Handling.REACTOR_BATCH -> reactor(BatchReactor()).observe(deposited, Batches.contextFor(deposited))
            Handling.REDUCER_EVENT -> reducer(PerEventReducer()).observe(opened, Batches.contextFor(opened))
            Handling.REDUCER_BATCH -> reducer(BatchReducer()).observe(deposited, Batches.contextFor(deposited))
        }
    }

    private fun SpanData.has(key: String) = attributes.asMap().keys.any { it.key == key }

    @ParameterizedTest
    @EnumSource(Handling::class)
    fun `handling is a consumer span of its own that names the observer and no event source`(handling: Handling) {
        run(handling)

        val span = exported.finishedSpanItems.single { it.name == handling.spanName }
        assertEquals(SpanKind.CONSUMER, span.kind)
        assertEquals(WellKnownTelemetryNames.SCOPE, span.instrumentationScopeInfo.name)
        assertFalse(span.parentSpanContext.isValid)
        assertTrue(span.has(WellKnownTelemetryNames.OBSERVER_ID))
        assertEquals(handling.observerType, span.attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.OBSERVER_TYPE)))
        assertEquals("success", span.attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.OBSERVER_OUTCOME)))
        assertTrue(span.has(WellKnownTelemetryNames.EVENT_SEQUENCE_ID))
        assertTrue(span.has("chronicle.observer_id"))
        if (handling.batch) {
            assertEquals(1L, span.attributes.get(AttributeKey.longKey(WellKnownTelemetryNames.EVENT_COUNT)))
        } else {
            assertTrue(span.has(WellKnownTelemetryNames.EVENT_TYPE_ID))
            assertTrue(span.has(WellKnownTelemetryNames.SEQUENCE_NUMBER))
            assertTrue(span.has(WellKnownTelemetryNames.REPLAY))
        }
        assertFalse(span.has("cratis.event_source.id"))
        assertFalse(span.has("chronicle.event_source_id"))
    }

    @Test
    fun `a handler that throws is told by its type and never by what it said`() {
        val opened = page(partition("a", event(1, "a", AccountOpened("ann"))))
        runBlocking { reactor(FailingReactor()).observe(opened, Batches.contextFor(opened)) }

        val span = exported.finishedSpanItems.single()
        assertEquals(StatusCode.ERROR, span.status.statusCode)
        assertEquals("", span.status.description)
        assertEquals("java.lang.IllegalStateException", span.attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.ERROR_TYPE)))
        val everything = span.attributes.asMap().values.map { it.toString() } +
            span.events.flatMap { e -> e.attributes.asMap().values.map { it.toString() } }
        assertTrue(everything.none { it.contains("secret") })
    }
}
