// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.eventSequences

import Cratis.Chronicle.Contracts.Sequences.EventSequencesGrpcKt
import Cratis.Chronicle.Contracts.Sequences.Sequences
import io.cratis.chronicle.ChronicleOptions
import io.cratis.chronicle.events.CompensationFor
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.java.BlockingEventSequence
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.Instant
import java.util.logging.Handler
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@EventType("seat-reserved")
private data class SeatReserved(val seat: String)

@EventType("seat-released")
@CompensationFor(SeatReserved::class)
private data class SeatReleased(val reason: String)

private class RecordingObserver : IAppendOutcomeObserver {
    val calls = mutableListOf<Pair<EventSequenceId, List<AppendedEventWithResult>>>()
    val coroutineNames = mutableListOf<String?>()

    override suspend fun onAppended(sequence: EventSequenceId, results: List<AppendedEventWithResult>) {
        calls += sequence to results
        coroutineNames += coroutineContext[CoroutineName]?.name
    }
}

class AppendOutcomeObserverTests {
    private val both = setOf(SCHEDULED_APPENDS_CAPABILITY, APPEND_WITH_SCHEDULES_CAPABILITY)

    private fun sequence(stub: EventSequencesGrpcKt.EventSequencesCoroutineStub, vararg observers: IAppendOutcomeObserver) =
        EventSequence(EventSequenceId.eventLog, "my-store", "default", stub).also {
            it.appendOutcomeObservers = observers.toList()
            it.advertisedCapabilities = { both }
        }

    private fun appended(sequenceNumber: Long) = Sequences.CommandResult_AppendResponse.newBuilder()
        .setIsAuthorized(true)
        .setResponse(Sequences.AppendResponse.newBuilder().setSequenceNumber(sequenceNumber))
        .build()

    private fun rejectedByConstraint() = Sequences.CommandResult_AppendResponse.newBuilder()
        .setIsAuthorized(true)
        .setResponse(
            Sequences.AppendResponse.newBuilder().addConstraintViolations(
                Sequences.ConstraintViolation.newBuilder().setConstraintName("unique-seat").setMessage("Seat taken")
            )
        )
        .build()

    private fun appendedMany(vararg sequenceNumbers: Long) = Sequences.CommandResult_AppendManyResponse.newBuilder()
        .setIsAuthorized(true)
        .setResponse(Sequences.AppendManyResponse.newBuilder().addAllSequenceNumbers(sequenceNumbers.toList()))
        .build()

    @Test
    fun `an ignored constraint rejection reaches the observer before the append returns, in the appender's context`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns rejectedByConstraint()
        val observer = RecordingObserver()

        withContext(CoroutineName("register-passenger")) {
            sequence(stub, observer).append("seat-1", SeatReserved("1A"))
            // The result is ignored; the observer has seen it already.
            assertEquals(1, observer.calls.size)
        }

        val (id, results) = observer.calls.single()
        assertEquals(EventSequenceId.eventLog, id)
        assertFalse(results.single().result.isSuccess)
        assertEquals("unique-seat", results.single().result.constraintViolations.single().constraintId)
        assertEquals("register-passenger", observer.coroutineNames.single())
    }

    @Test
    fun `every outcome is delivered without a collector, beyond the append operations buffer`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns appended(1)
        val observer = RecordingObserver()
        val sequence = sequence(stub, observer)

        repeat(200) { sequence.append("seat-$it", SeatReserved("$it")) }

        assertEquals(200, observer.calls.size)
    }

    @Test
    fun `a batch is delivered once with all of its results`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.appendMany(any(), any()) } returns appendedMany(3, 4)
        val observer = RecordingObserver()

        sequence(stub, observer).appendMany("flight-1", listOf(SeatReserved("1A"), SeatReserved("1B")))

        assertEquals(listOf(3L, 4L), observer.calls.single().second.map { it.result.sequenceNumberValue })
    }

    @Test
    fun `an append with schedules is delivered once`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.appendManyForEventSources(any(), any()) } returns appendedMany(7)
        val observer = RecordingObserver()
        val schedule = ScheduledEvent(
            "release:1A",
            Instant.parse("2026-12-24T10:00:00Z"),
            EventForEventSourceId("seat-1", SeatReleased("expired"))
        )

        sequence(stub, observer).appendManyWithSchedules(listOf(EventForEventSourceId("seat-1", SeatReserved("1A"))), listOf(schedule))

        assertEquals(7L, observer.calls.single().second.single().result.sequenceNumberValue)
    }

    @Test
    fun `a compensation is delivered once with the link to the compensated event`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.compensate(any(), any()) } returns appended(9)
        val observer = RecordingObserver()

        sequence(stub, observer).compensate(EventSequenceNumber(8), SeatReleased("cancelled"))

        val entry = observer.calls.single().second.single()
        assertEquals(9L, entry.result.sequenceNumberValue)
        assertEquals(8L, entry.context.compensationFor)
    }

    @Test
    fun `an append through the blocking Java facade is delivered once`() {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns appended(5)
        val observer = RecordingObserver()

        BlockingEventSequence(sequence(stub, observer)).append("seat-1", SeatReserved("1A"))

        assertEquals(5L, observer.calls.single().second.single().result.sequenceNumberValue)
    }

    @Test
    fun `a throwing observer changes neither the result nor later observers, and causes no retry`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns appended(11)
        val failing = IAppendOutcomeObserver { _, _ -> throw IllegalStateException("observer broke") }
        val later = RecordingObserver()

        val result = sequence(stub, failing, later).append("seat-1", SeatReserved("1A"))

        assertTrue(result.isSuccess)
        assertEquals(11L, result.sequenceNumberValue)
        assertEquals(1, later.calls.size)
        coVerify(exactly = 1) { stub.append(any(), any()) }
    }

    @Test
    fun `an interrupted observer keeps the interrupt flag, does not fail the committed append and later observers run`() =
        runBlocking {
            val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
            coEvery { stub.append(any(), any()) } returns appended(14)
            val interrupted = IAppendOutcomeObserver { _, _ -> throw InterruptedException("observer interrupted") }
            val later = RecordingObserver()

            val result = try {
                sequence(stub, interrupted, later).append("seat-1", SeatReserved("1A"))
            } finally {
                assertTrue(Thread.interrupted(), "the observer's interrupt must be restored on the appender thread")
            }

            assertTrue(result.isSuccess)
            assertEquals(14L, result.sequenceNumberValue)
            assertEquals(1, later.calls.size)
            coVerify(exactly = 1) { stub.append(any(), any()) }
        }

    @Test
    fun `an observer assertion failure is isolated and logged without payload`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns appended(73)
        val payload = "private-seat-label"
        val failing = IAppendOutcomeObserver { _, _ -> throw AssertionError(payload) }
        val later = RecordingObserver()
        val records = mutableListOf<LogRecord>()
        val appenderThread = Thread.currentThread().id
        val logger = Logger.getLogger(IAppendOutcomeObserver::class.java.name)
        val handler = object : Handler() {
            override fun publish(record: LogRecord) {
                if (record.longThreadID == appenderThread) records += record
            }
            override fun flush() = Unit
            override fun close() = Unit
        }

        logger.addHandler(handler)
        val result = try {
            sequence(stub, failing, later).append("seat-1", SeatReserved(payload))
        } finally {
            logger.removeHandler(handler)
        }

        assertTrue(result.isSuccess)
        assertEquals(73L, result.sequenceNumberValue)
        assertEquals(result, later.calls.single().second.single().result)
        val record = records.single()
        assertTrue(record.message.contains(failing.javaClass.name))
        assertTrue(record.message.contains("seat-reserved"))
        assertTrue(record.message.contains("73"))
        assertFalse(record.message.contains(payload))
        assertNull(record.thrown)
    }

    @Test
    fun `an observer's own timeout is its failure, not a cancellation of the append`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns appended(12)
        val timingOut = IAppendOutcomeObserver { _, _ -> withTimeout(1) { awaitCancellation() } }
        val later = RecordingObserver()

        val result = sequence(stub, timingOut, later).append("seat-1", SeatReserved("1A"))

        assertEquals(12L, result.sequenceNumberValue)
        assertEquals(1, later.calls.size)
    }

    @Test
    fun `cancelling the appender while an observer runs cancels the append`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns appended(13)
        val cancelsAppender = IAppendOutcomeObserver { _, _ ->
            currentCoroutineContext().job.cancel()
            yield()
        }
        val later = RecordingObserver()
        var returned = false

        val appending = launch {
            sequence(stub, cancelsAppender, later).append("seat-1", SeatReserved("1A"))
            returned = true
        }
        appending.join()

        assertTrue(appending.isCancelled)
        assertFalse(returned)
        assertTrue(later.calls.isEmpty())
    }

    @Test
    fun `an observer cannot alter what the caller or later observers see`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.append(any(), any()) } returns rejectedByConstraint()
        val mutating = IAppendOutcomeObserver { _, results ->
            @Suppress("UNCHECKED_CAST")
            (results.single().result.constraintViolations as MutableList<ConstraintViolation>).clear()
        }
        val clearing = IAppendOutcomeObserver { _, results -> (results as MutableList<AppendedEventWithResult>).clear() }
        val later = RecordingObserver()

        val result = sequence(stub, mutating, clearing, later).append("seat-1", SeatReserved("1A"))

        assertEquals(1, result.constraintViolations.size)
        assertEquals(1, later.calls.single().second.single().result.constraintViolations.size)
    }

    @Test
    fun `options carry the observers through later with calls`() {
        val observer = RecordingObserver()

        val options = ChronicleOptions.development()
            .withAppendOutcomeObservers(observer)
            .withMultiplexObservation(false)

        assertSame(observer, options.appendOutcomeObservers.single())
    }
}
