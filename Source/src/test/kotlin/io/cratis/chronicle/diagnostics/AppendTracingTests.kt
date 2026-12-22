// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import Cratis.Chronicle.Contracts.Sequences.Sequences
import Cratis.Chronicle.Contracts.Sequences.EventSequencesGrpcKt
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.eventSequences.EventSequence
import io.cratis.chronicle.eventSequences.EventSequenceId
import io.cratis.chronicle.events.EventType
import io.mockk.coEvery
import io.mockk.mockk
import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.sdk.trace.data.SpanData
import io.opentelemetry.sdk.OpenTelemetrySdk
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter
import io.opentelemetry.sdk.trace.SdkTracerProvider
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor
import kotlinx.coroutines.runBlocking
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

@EventType
private data class EmployeeHired(val name: String)

/**
 * Appending is the operation most worth seeing in a trace, so these follow one all the way through
 * the real [EventSequence] rather than testing the tracing helper on its own.
 */
class AppendTracingTests {

    private lateinit var exported: InMemorySpanExporter
    private lateinit var traces: ChronicleTraces

    @BeforeEach
    fun establish() {
        exported = InMemorySpanExporter.create()
        val sdk = OpenTelemetrySdk.builder()
            .setTracerProvider(
                SdkTracerProvider.builder()
                    .addSpanProcessor(SimpleSpanProcessor.create(exported))
                    .build()
            )
            .build()
        traces = ChronicleTraces(sdk)
    }

    private fun sequenceFor(stub: EventSequencesGrpcKt.EventSequencesCoroutineStub) =
        EventSequence(EventSequenceId.eventLog, "my-store", "default", stub, traces)

    private fun stubThatAppends(): EventSequencesGrpcKt.EventSequencesCoroutineStub =
        mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>().also {
            coEvery { it.append(any(), any()) } returns
                Sequences.CommandResult_AppendResponse.newBuilder()
                    .setIsAuthorized(true)
                    .setResponse(Sequences.AppendResponse.newBuilder().setSequenceNumber(0).build())
                    .build()
        }

    enum class Operation(val spanName: String) {
        APPEND(WellKnownTelemetryNames.APPEND),
        COMPENSATE(WellKnownTelemetryNames.COMPENSATE),
        APPEND_MANY(WellKnownTelemetryNames.APPEND_MANY)
    }

    private fun appendResponse(vararg errors: String) =
        Sequences.CommandResult_AppendResponse.newBuilder()
            .setIsAuthorized(true)
            .setResponse(Sequences.AppendResponse.newBuilder().setSequenceNumber(0).addAllErrors(errors.toList()).build())
            .build()

    private fun stubFor(operation: Operation, outcome: () -> Any = { appendResponse() }): EventSequencesGrpcKt.EventSequencesCoroutineStub {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        when (operation) {
            Operation.APPEND -> coEvery { stub.append(any(), any()) } answers { outcome() as Sequences.CommandResult_AppendResponse }
            Operation.COMPENSATE -> coEvery { stub.compensate(any(), any()) } answers { outcome() as Sequences.CommandResult_AppendResponse }
            Operation.APPEND_MANY -> coEvery { stub.appendManyForEventSources(any(), any()) } answers {
                Sequences.CommandResult_AppendManyResponse.newBuilder()
                    .setIsAuthorized(true)
                    .setResponse(Sequences.AppendManyResponse.newBuilder().build())
                    .build()
            }
        }
        return stub
    }

    private suspend fun run(operation: Operation, stub: EventSequencesGrpcKt.EventSequencesCoroutineStub) {
        val sequence = sequenceFor(stub)
        when (operation) {
            Operation.APPEND -> sequence.append("employee-1", EmployeeHired("Ada"))
            Operation.COMPENSATE -> sequence.compensate(EventSequenceNumber(1), EmployeeHired("Ada"))
            Operation.APPEND_MANY -> sequence.appendMany(listOf(EventForEventSourceId("employee-1", EmployeeHired("Ada"))))
        }
    }

    private fun SpanData.has(key: String) = attributes.asMap().keys.any { it.key == key }

    @ParameterizedTest
    @EnumSource(Operation::class)
    fun `an operation is a client span in the Cratis scope carrying the registry attributes and the legacy duplicates`(operation: Operation) = runBlocking {
        run(operation, stubFor(operation))

        val span = exported.finishedSpanItems.single()
        assertEquals(operation.spanName, span.name)
        assertEquals(SpanKind.CLIENT, span.kind)
        assertEquals(WellKnownTelemetryNames.SCOPE, span.instrumentationScopeInfo.name)
        val attributes = span.attributes
        assertEquals(EventSequenceId.eventLog.value, attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.EVENT_SEQUENCE_ID)))
        assertEquals("my-store", attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.EVENT_STORE)))
        assertEquals("default", attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.NAMESPACE)))
        assertEquals(EventSequenceId.eventLog.value, attributes.get(AttributeKey.stringKey("chronicle.event_sequence_id")))
        assertEquals("my-store", attributes.get(AttributeKey.stringKey("chronicle.event_store")))
        assertEquals("default", attributes.get(AttributeKey.stringKey("chronicle.namespace")))
        assertTrue(span.has(WellKnownTelemetryNames.CORRELATION_ID))
        assertEquals("success", attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.APPEND_OUTCOME)))
        assertEquals(StatusCode.UNSET, span.status.statusCode)
        assertFalse(span.has("cratis.event_source.id"))
        assertFalse(span.has("chronicle.event_source_id"))
    }

    @ParameterizedTest
    @EnumSource(value = Operation::class, names = ["APPEND", "COMPENSATE"])
    fun `a single event append carries the event type and its legacy duplicate`(operation: Operation) = runBlocking {
        run(operation, stubFor(operation))

        val attributes = exported.finishedSpanItems.single().attributes
        assertEquals("EmployeeHired", attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.EVENT_TYPE_ID)))
        assertEquals("EmployeeHired", attributes.get(AttributeKey.stringKey("chronicle.event_type")))
        assertEquals(1L, attributes.get(AttributeKey.longKey(WellKnownTelemetryNames.EVENT_TYPE_GENERATION)))
    }

    @Test
    fun `a batch carries how many events it held`() = runBlocking {
        val stub = stubFor(Operation.APPEND_MANY)

        sequenceFor(stub).appendMany(
            listOf(
                EventForEventSourceId("employee-1", EmployeeHired("Ada")),
                EventForEventSourceId("employee-2", EmployeeHired("Grace"))
            )
        )

        val attributes = exported.finishedSpanItems.single().attributes
        assertEquals(2L, attributes.get(AttributeKey.longKey(WellKnownTelemetryNames.EVENT_COUNT)))
        assertEquals(2L, attributes.get(AttributeKey.longKey("chronicle.event_count")))
    }

    @ParameterizedTest
    @ValueSource(strings = ["IllegalStateException", "Refused", "Success"])
    fun `how an append ends is told without leaking what the exception said`(ending: String) {
        val stub = stubFor(Operation.APPEND) {
            when (ending) {
                "IllegalStateException" -> throw IllegalStateException("secret evt-42")
                "Refused" -> appendResponse("nope")
                else -> appendResponse()
            }
        }

        runCatching { runBlocking { run(Operation.APPEND, stub) } }

        val span = exported.finishedSpanItems.single()
        val outcome = span.attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.APPEND_OUTCOME))
        when (ending) {
            "IllegalStateException" -> {
                assertEquals("error", outcome)
                assertEquals(StatusCode.ERROR, span.status.statusCode)
                assertEquals("java.lang.IllegalStateException", span.attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.ERROR_TYPE)))
                val exception = span.events.single { it.name == WellKnownTelemetryNames.EXCEPTION_EVENT }
                assertEquals(setOf(WellKnownTelemetryNames.EXCEPTION_TYPE), exception.attributes.asMap().keys.map { it.key }.toSet())
            }
            "Refused" -> {
                assertEquals("rejected", outcome)
                assertEquals(StatusCode.ERROR, span.status.statusCode)
                assertEquals("rejected", span.attributes.get(AttributeKey.stringKey(WellKnownTelemetryNames.ERROR_TYPE)))
            }
            else -> {
                assertEquals("success", outcome)
                assertEquals(StatusCode.UNSET, span.status.statusCode)
            }
        }
        assertTrue(span.status.description.isEmpty())
        val everything = span.attributes.asMap().values.map { it.toString() } +
            span.events.flatMap { e -> e.attributes.asMap().values.map { it.toString() } }
        assertTrue(everything.none { it.contains("secret") || it.contains("evt-42") })
        assertNull(span.events.firstOrNull { it.attributes.asMap().keys.any { k -> k.key == "exception.stacktrace" } })
    }

    @Test
    fun `an empty batch never reaches the kernel and produces no span`() = runBlocking {
        sequenceFor(mockk()).appendMany(emptyList())

        assertEquals(0, exported.finishedSpanItems.size)
    }
}
