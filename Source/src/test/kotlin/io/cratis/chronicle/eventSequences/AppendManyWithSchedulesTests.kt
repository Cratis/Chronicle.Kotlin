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
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@EventType("trial-granted-with-end")
private data class TrialGrantedWithEnd(val days: Int)

@EventType("trial-expired-with-end")
private data class TrialExpiredWithEnd(val endsAt: String)

class AppendManyWithSchedulesTests {
    private val due = Instant.parse("2026-12-15T10:00:00Z")
    private val both = setOf(SCHEDULED_APPENDS_CAPABILITY, APPEND_WITH_SCHEDULES_CAPABILITY)

    private fun sequence(stub: EventSequencesGrpcKt.EventSequencesCoroutineStub, advertised: Set<String> = both) =
        EventSequence(EventSequenceId.eventLog, "my-store", "default", stub).also { it.advertisedCapabilities = { advertised } }

    private fun committed() = Sequences.CommandResult_AppendManyResponse.newBuilder()
        .setIsAuthorized(true)
        .setResponse(
            Sequences.AppendManyResponse.newBuilder()
                .addSequenceNumbers(7)
                .addSchedules(Sequences.ScheduleAppendResult.newBuilder().setStatus(Sequences.ScheduleAppendStatus.Scheduled).setRevision(1))
        )
        .build()

    private fun refused(vararg errors: String) = Sequences.CommandResult_AppendManyResponse.newBuilder()
        .setIsAuthorized(true)
        .setResponse(Sequences.AppendManyResponse.newBuilder().addAllErrors(errors.toList()))
        .build()

    private val granted = listOf(EventForEventSourceId("vessel-1", TrialGrantedWithEnd(14)))
    private fun expiry(key: String = "trial:vessel-1") =
        ScheduledEvent(key, due, EventForEventSourceId("vessel-1", TrialExpiredWithEnd("2026-12-15T10:00:00Z")))

    @Test
    fun `sends the events and the schedules in one request`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        val request = slot<Sequences.AppendManyForEventSourcesRequest>()
        coEvery { stub.appendManyForEventSources(capture(request), any()) } returns committed()

        val result = sequence(stub).appendManyWithSchedules(granted, listOf(expiry()))

        assertEquals(1, request.captured.eventsCount)
        assertEquals("trial-granted-with-end", request.captured.getEvents(0).eventType.id)
        assertEquals(1, request.captured.schedulesCount)
        val scheduled = request.captured.getSchedules(0)
        assertEquals("trial:vessel-1", scheduled.key)
        assertEquals("vessel-1", scheduled.event.eventSourceId)
        assertEquals("trial-expired-with-end", scheduled.event.eventType.id)
        assertTrue(scheduled.event.content.contains("2026-12-15T10:00:00Z"))
        assertTrue(result.isSuccess)
        assertEquals(listOf(ScheduleAppendStatus.SCHEDULED), result.schedules.map { it.status })
        assertEquals(listOf(1L), result.schedules.map { it.revision })
    }

    @Test
    fun `a refused schedule is a failed append with no schedules`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        coEvery { stub.appendManyForEventSources(any(), any()) } returns refused("SchedulesRefused", "Scheduled append: invalid")

        val result = sequence(stub).appendManyWithSchedules(granted, listOf(expiry()))

        assertFalse(result.isSuccess)
        assertTrue(result.errors.first().isSchedulesRefused)
        assertTrue(result.schedules.isEmpty())
    }

    @Test
    fun `refuses a kernel that cannot commit them together and sends nothing`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()

        assertThrows(ScheduledAppendsNotSupported::class.java) {
            runBlocking { sequence(stub, setOf(SCHEDULED_APPENDS_CAPABILITY)).appendManyWithSchedules(granted, listOf(expiry())) }
        }

        coVerify(exactly = 0) { stub.appendManyForEventSources(any(), any()) }
    }

    @Test
    fun `refuses invalid arguments before sending`() = runBlocking {
        val stub = mockk<EventSequencesGrpcKt.EventSequencesCoroutineStub>()
        val events = sequence(stub)

        assertThrows(IllegalArgumentException::class.java) { runBlocking { events.appendManyWithSchedules(emptyList(), listOf(expiry())) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { events.appendManyWithSchedules(granted, listOf(expiry("  "))) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { events.appendManyWithSchedules(granted, listOf(expiry(), expiry())) } }

        coVerify(exactly = 0) { stub.appendManyForEventSources(any(), any()) }
    }
}
