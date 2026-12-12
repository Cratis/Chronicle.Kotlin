// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.java

import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchLease
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.BranchReference
import io.cratis.chronicle.branches.IBranch
import io.cratis.chronicle.branches.IBranches
import io.cratis.chronicle.branches.RehearsalName
import io.cratis.chronicle.branches.reactorRunsIn
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventTypeDescriptor
import io.cratis.chronicle.events.EventTypeId
import io.cratis.chronicle.identity.Identity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.Duration
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Rehearsals and branches used from Java, through the blocking API. */
class BlockingBranchesTests {

    private val simulationId = UUID.fromString("5f0c1c5e-7b8a-4f0e-9a43-2a1f3c1d9e11")

    @Test
    fun `java starts a branch of a rehearsal and merges the events it chose`() {
        val branches = mockk<IBranches>(relaxUnitFun = true)
        val started = mockk<IBranch>()
        every { started.forkPoint } returns EventSequenceNumber(42)
        coEvery { started.merge(any()) } returns started
        coEvery {
            branches.start(BranchName("Simulation"), BranchId(simulationId.toString()), RehearsalName("Staging"), any(), listOf("what-if"))
        } returns started

        JavaBranchesUsage.startAndMerge(BlockingBranches(branches), simulationId)

        coVerify { branches.registerRehearsal(RehearsalName("Staging"), true) }
        coVerify {
            branches.start(
                BranchName("Simulation"),
                BranchId(simulationId.toString()),
                RehearsalName("Staging"),
                BranchLease(Duration.ofDays(2), Duration.ofDays(7)),
                listOf("what-if"),
            )
        }
        coVerify { started.merge(listOf(EventSequenceNumber(43), EventSequenceNumber(45))) }
    }

    @Test
    fun `a reactor written in java opts in to every branch name it repeats`() {
        val branch = "default~main~abcdefghij"

        assertTrue(reactorRunsIn(branch, BranchName("Simulation"), JavaBranchesUsage.JavaQuoteCalculator::class))
        assertTrue(reactorRunsIn(branch, BranchName("Forecast"), JavaBranchesUsage.JavaQuoteCalculator::class))
    }

    @Test
    fun `a reactor written in java reads the rehearsal and branch of an event`() {
        val context = EventContext(
            sequenceNumber = 1,
            eventSourceId = "quote-1",
            eventType = EventTypeDescriptor(EventTypeId("QuoteRequested")),
            occurred = Instant.EPOCH,
            correlationId = UUID(0, 0),
            causedBy = Identity.unknown,
            rehearsal = RehearsalName("Staging"),
            branch = BranchReference(BranchName("Simulation"), BranchId("sim-1")),
        )

        assertEquals("Staging/Simulation/sim-1", JavaBranchesUsage.describe(context))
    }
}
