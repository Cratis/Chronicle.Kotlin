// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.eventSequences

import Cratis.Chronicle.Contracts.Sequences.EventSequencesGrpcKt
import Cratis.Chronicle.Contracts.Sequences.Sequences
import io.cratis.chronicle.events.EventType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@EventType("trial-ended-for-schedule")
private data class TrialEndedForSchedule(val endsAt: String)

class ScheduledAppendTests {
    private val due = Instant.parse("2026-12-15T10:00:00Z")

    private fun sequence(stub: EventSequencesGrpcKt.EventSequencesCoroutineStub, advertised: Set<String> = setOf(SCHEDULED_APPENDS_CAPABILITY)) =
        EventSequence(EventSequenceId.eventLog, "my-store", "default", stub).also { it.advertisedCapabilities = { advertised } }

    private fun scheduled(status: Sequences.ScheduleAppendStatus, revision: Long = 1, vararg errors: String) =
        Sequences.CommandResult_ScheduleAppendResponse.newBuilder()
            .setIsAuthorized(true)
            .setResponse(Sequences.ScheduleAppendResponse.newBuilder().setStatus(status).setRevision(revision).addAllErrors(errors.toList()))
            .build()

    private fun cancelled(status: Sequences.CancelScheduledAppendStatus) =
        Sequences.CommandResult_CancelScheduledAppendResponse.newBuilder()
            .setIsAuthorized(true)
            .setResponse(Sequences.CancelScheduledAppendResponse.newBuilder().setStatus(status))
            .build()

    private fun snapshot(state: Sequences.ScheduledAppendState, sequenceNumber: Long = 0) =
        Sequences.ScheduledAppendSnapshotResponse.newBuilder()
            .setKey("trial:vessel-1").setRevision(2).setEventSourceId("vessel-1").setEventType("trial-ended-for-schedule+1")
            .setState(state).setAttempts(1).setSequenceNumber(sequenceNumber)
            .setDue(Sequences.SerializableDateTimeOffset.newBuilder().setValue("2026-12-15T10:00:00Z"))
            .setEndedAt(Sequences.SerializableDateTimeOffset.newBuilder().setValue("2026-12-15T10:00:01Z"))
            .build()

    @Test
    fun `scheduling sends the key, the due time, the event source and the event`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        val request = slot<Sequences.ScheduleAppendRequest>()
        coEvery { stub.scheduleAppend(capture(request), any()) } returns scheduled(Sequences.ScheduleAppendStatus.Scheduled)
        val correlationId = UUID.randomUUID()
        val occurred = Instant.parse("2026-12-01T09:00:00Z")

        val result = sequence(stub).scheduleAppend(
            "trial:vessel-1", due, "vessel-1", TrialEndedForSchedule("later"),
            ScheduleAppendOptions(correlationId = correlationId, tags = listOf("a"), occurred = occurred)
        )

        assertEquals(ScheduleAppendStatus.SCHEDULED, result.status)
        assertEquals(1L, result.revision)
        assertTrue(result.isScheduled)
        assertEquals("my-store", request.captured.eventStore)
        assertEquals("default", request.captured.namespace)
        assertEquals(EventSequenceId.eventLog.value, request.captured.eventSequenceId)
        assertEquals("trial:vessel-1", request.captured.key)
        assertEquals("2026-12-15T10:00:00Z", request.captured.due.value)
        assertEquals("vessel-1", request.captured.eventSourceId)
        assertEquals("trial-ended-for-schedule", request.captured.eventType.id)
        assertTrue(request.captured.content.contains("later"))
        assertEquals(listOf("a"), request.captured.tagsList)
        assertEquals("2026-12-01T09:00:00Z", request.captured.occurred.value)
        assertEquals("vessel-1", request.captured.subject)
    }

    @Test
    fun `scheduling reports every outcome`() = runBlocking {
        val cases = listOf(
            Triple(Sequences.ScheduleAppendStatus.AlreadyScheduled, ScheduleAppendStatus.ALREADY_SCHEDULED, true),
            Triple(Sequences.ScheduleAppendStatus.SCHEDULE_APPEND_STATUS_Delivering, ScheduleAppendStatus.DELIVERING, false),
            Triple(Sequences.ScheduleAppendStatus.Rejected, ScheduleAppendStatus.REJECTED, false)
        )
        for ((wire, status, isScheduled) in cases) {
            val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
            coEvery { stub.scheduleAppend(any(), any()) } returns scheduled(wire, 0, "not registered")

            val result = sequence(stub).scheduleAppend("k", due, "s", TrialEndedForSchedule("x"))

            assertEquals(status, result.status)
            assertEquals(isScheduled, result.isScheduled)
            assertEquals(listOf("not registered"), result.errors)
        }
    }

    @Test
    fun `every call refuses a kernel without the capability and sends nothing`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        val sequence = sequence(stub, advertised = emptySet())

        assertFalse(sequence.supportsScheduledAppends)
        assertThrows(ScheduledAppendsNotSupported::class.java) { runBlocking { sequence.scheduleAppend("k", due, "s", TrialEndedForSchedule("x")) } }
        assertThrows(ScheduledAppendsNotSupported::class.java) { runBlocking { sequence.cancelScheduledAppend("k") } }
        assertThrows(ScheduledAppendsNotSupported::class.java) { runBlocking { sequence.getScheduledAppend("k") } }
        assertThrows(ScheduledAppendsNotSupported::class.java) { runBlocking { sequence.getScheduledAppends() } }
        coVerify(exactly = 0) { stub.scheduleAppend(any(), any()) }
        coVerify(exactly = 0) { stub.cancelScheduledAppend(any(), any()) }
        coVerify(exactly = 0) { stub.getScheduledAppend(any(), any()) }
        coVerify(exactly = 0) { stub.getScheduledAppends(any(), any()) }
    }

    @Test
    fun `a sequence implementation that does not support scheduled appends says so`() {
        val unsupported = object : IEventSequence by mockk(relaxed = true) {
            override suspend fun scheduleAppend(key: String, due: Instant, eventSourceId: String, event: Any, options: ScheduleAppendOptions?) =
                throw ScheduledAppendsNotSupported(this::class.java)
        }

        assertThrows(ScheduledAppendsNotSupported::class.java) { runBlocking { unsupported.scheduleAppend("k", due, "s", TrialEndedForSchedule("x")) } }
    }

    @Test
    fun `scheduling refuses a blank key and sends nothing`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { sequence(stub).scheduleAppend("  ", due, "s", TrialEndedForSchedule("x")) }
        }
        coVerify(exactly = 0) { stub.scheduleAppend(any(), any()) }
    }

    @Test
    fun `cancelling reports every outcome`() = runBlocking {
        val cases = listOf(
            Triple(Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Cancelled, CancelScheduledAppendStatus.CANCELLED, true),
            Triple(Sequences.CancelScheduledAppendStatus.NotFound, CancelScheduledAppendStatus.NOT_FOUND, false),
            Triple(Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Delivered, CancelScheduledAppendStatus.DELIVERED, false),
            Triple(Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Delivering, CancelScheduledAppendStatus.DELIVERING, false),
            Triple(Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Failed, CancelScheduledAppendStatus.FAILED, false),
            Triple(Sequences.CancelScheduledAppendStatus.AlreadyCancelled, CancelScheduledAppendStatus.ALREADY_CANCELLED, true)
        )
        for ((wire, status, isCancelled) in cases) {
            val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
            val request = slot<Sequences.CancelScheduledAppendRequest>()
            coEvery { stub.cancelScheduledAppend(capture(request), any()) } returns cancelled(wire)

            val result = sequence(stub).cancelScheduledAppend("trial:vessel-1")

            assertEquals(status, result.status)
            assertEquals(isCancelled, result.isCancelled)
            assertEquals("trial:vessel-1", request.captured.key)
            assertEquals(EventSequenceId.eventLog.value, request.captured.eventSequenceId)
        }
    }

    @Test
    fun `getting converts a delivered schedule`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.getScheduledAppend(any(), any()) } returns Sequences.QueryResult_ScheduledAppendSnapshotResponse.newBuilder()
            .setIsAuthorized(true).setData(snapshot(Sequences.ScheduledAppendState.SCHEDULED_APPEND_STATE_Delivered, 42)).build()

        val schedule = sequence(stub).getScheduledAppend("trial:vessel-1")!!

        assertEquals("trial:vessel-1", schedule.key)
        assertEquals(2L, schedule.revision)
        assertEquals(ScheduledAppendState.DELIVERED, schedule.state)
        assertEquals(due, schedule.due)
        assertEquals(Instant.parse("2026-12-15T10:00:01Z"), schedule.endedAt)
        assertEquals(42L, schedule.sequenceNumber?.value)
        assertNull(schedule.nextAttempt)
        assertNull(schedule.lastError)
    }

    @Test
    fun `getting returns null for a key without a schedule`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.getScheduledAppend(any(), any()) } returns
            Sequences.QueryResult_ScheduledAppendSnapshotResponse.newBuilder().setIsAuthorized(true).build()

        assertNull(sequence(stub).getScheduledAppend("unknown"))
    }

    @Test
    fun `a schedule that was not delivered has no sequence number`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.getScheduledAppend(any(), any()) } returns Sequences.QueryResult_ScheduledAppendSnapshotResponse.newBuilder()
            .setIsAuthorized(true).setData(snapshot(Sequences.ScheduledAppendState.SCHEDULED_APPEND_STATE_Pending)).build()

        val schedule = sequence(stub).getScheduledAppend("k")!!

        assertEquals(ScheduledAppendState.PENDING, schedule.state)
        assertNull(schedule.sequenceNumber)
    }

    @Test
    fun `listing narrows by event source, state and limit`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        val requests = mutableListOf<Sequences.GetScheduledAppendsRequest>()
        coEvery { stub.getScheduledAppends(capture(requests), any()) } returns
            Sequences.QueryResult_IEnumerable_ScheduledAppendSnapshotResponse.newBuilder()
                .setIsAuthorized(true).addData(snapshot(Sequences.ScheduledAppendState.SCHEDULED_APPEND_STATE_Pending)).build()
        val sequence = sequence(stub)

        val schedules = sequence.getScheduledAppends("vessel-1", ScheduledAppendState.FAILED, 5)
        sequence.getScheduledAppends()

        assertEquals(listOf("trial:vessel-1"), schedules.map { it.key })
        assertEquals("vessel-1", requests[0].eventSourceId)
        assertEquals(Sequences.ScheduledAppendStateFilter.SCHEDULED_APPEND_STATE_FILTER_Failed, requests[0].state)
        assertEquals(5, requests[0].limit)
        assertEquals("", requests[1].eventSourceId)
        assertEquals(Sequences.ScheduledAppendStateFilter.Any, requests[1].state)
        assertEquals(0, requests[1].limit)
    }
}
