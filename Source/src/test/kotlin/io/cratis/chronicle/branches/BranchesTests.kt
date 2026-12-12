// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import Cratis.Chronicle.Contracts.Branches.BranchesGrpcKt
import Cratis.Chronicle.Contracts.Branches.BranchesOuterClass
import bcl.Bcl
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Duration
import java.time.OffsetDateTime
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Rehearsals and branches are kept by the kernel; the client starts, renews, discards and merges them, and opens the
 * event store as seen from within one.
 */
class BranchesTests {

    private val stub = mockk<BranchesGrpcKt.BranchesCoroutineStub>()
    private val opened = mutableListOf<Pair<String, BranchName?>>()
    private val scopedStore = mockk<IEventStore>()
    private var opener: ((String, BranchName?) -> IEventStore)? = { namespace, branch ->
        opened += namespace to branch
        scopedStore
    }
    private val branches = Branches("my-store", "default", stub) { opener }

    private val simulation = BranchName("Simulation")
    private val simulationId = BranchId("sim-1")
    private val lease = BranchLease(Duration.ofDays(2), Duration.ofDays(7))

    private val accepted = BranchesOuterClass.CommandResult.newBuilder().setIsAuthorized(true).build()

    private fun information(
        kind: BranchesOuterClass.BranchKind = BranchesOuterClass.BranchKind.Branch,
        status: BranchesOuterClass.BranchStatus = BranchesOuterClass.BranchStatus.Active,
        name: String = "Simulation",
    ) = BranchesOuterClass.BranchInformationResponse.newBuilder()
        .setName(name)
        .setId("sim-1")
        .setKind(kind)
        .setOrigin("Main")
        .setForkPoint(42)
        .addTags("what-if")
        .setLeaseDuration(Bcl.TimeSpan.newBuilder().setValue(2).setScale(Bcl.TimeSpanScale.DAYS))
        .setGracePeriod(Bcl.TimeSpan.newBuilder().setValue(7).setScale(Bcl.TimeSpanScale.DAYS))
        .setStatus(status)
        .setStarted(BranchesOuterClass.SerializableDateTimeOffset.newBuilder().setValue("2026-12-12T10:00:00.0000000+01:00"))
        .setNamespace("default~main~abcdefghij")
        .build()

    private fun branchIsReadBack(information: BranchesOuterClass.BranchInformationResponse = information()) {
        coEvery { stub.getBranch(any(), any()) } returns BranchesOuterClass.QueryResult_BranchInformationResponse.newBuilder()
            .setIsAuthorized(true)
            .setData(information)
            .build()
    }

    @Test
    fun `starting a branch of production sends its lease in ticks and reads the started branch back`() = runBlocking {
        val request = slot<BranchesOuterClass.StartBranchRequest>()
        coEvery { stub.startBranch(capture(request), any()) } returns accepted
        branchIsReadBack()

        val branch = branches.start(simulation, simulationId, lease, listOf("what-if"))

        assertEquals("my-store", request.captured.eventStore)
        assertEquals("default", request.captured.namespace)
        assertEquals("Simulation", request.captured.name)
        assertEquals("sim-1", request.captured.id)
        assertEquals("Main", request.captured.origin)
        assertEquals(listOf("what-if"), request.captured.tagsList)
        assertEquals(Bcl.TimeSpanScale.TICKS, request.captured.leaseDuration.scale)
        assertEquals(Duration.ofDays(2).toNanos() / 100, request.captured.leaseDuration.value)
        assertEquals(Duration.ofDays(7).toNanos() / 100, request.captured.gracePeriod.value)
        assertEquals(EventSequenceNumber(42), branch.forkPoint)
        assertEquals(lease, branch.lease)
        assertEquals(BranchStatus.Active, branch.status)
        assertEquals(OffsetDateTime.parse("2026-12-12T10:00:00+01:00"), branch.started)
        assertNull(branch.leaseExpires)
    }

    @Test
    fun `starting a branch of a rehearsal starts it from the rehearsal`() = runBlocking {
        val request = slot<BranchesOuterClass.StartBranchRequest>()
        coEvery { stub.startBranch(capture(request), any()) } returns accepted
        branchIsReadBack()

        branches.start(simulation, simulationId, RehearsalName("Staging"), lease)

        assertEquals("Staging", request.captured.origin)
    }

    @Test
    fun `a branch is not started without a positive lease`() {
        assertThrows<InvalidBranchLease> {
            runBlocking { branches.start(simulation, simulationId, BranchLease(Duration.ZERO, Duration.ofDays(1))) }
        }

        coVerify(exactly = 0) { stub.startBranch(any(), any()) }
    }

    @Test
    fun `a branch the kernel refused to start is reported`() {
        coEvery { stub.startBranch(any(), any()) } returns BranchesOuterClass.CommandResult.newBuilder()
            .setIsAuthorized(true)
            .addExceptionMessages("A branch named 'Simulation' with id 'sim-1' already exists")
            .build()

        val rejected = assertThrows<ChronicleCommandRejected> {
            runBlocking { branches.start(simulation, simulationId, lease) }
        }

        assertEquals(
            "Chronicle rejected 'start branch 'Simulation' with id 'sim-1'': A branch named 'Simulation' with id 'sim-1' already exists",
            rejected.message,
        )
    }

    @Test
    fun `a branch that does not exist is not found`() = runBlocking {
        coEvery { stub.getBranch(any(), any()) } returns BranchesOuterClass.QueryResult_BranchInformationResponse.newBuilder()
            .setIsAuthorized(true)
            .build()

        assertNull(branches.get(simulation, simulationId))
    }

    @Test
    fun `the open branches with a name leave out rehearsals`() = runBlocking {
        coEvery { stub.getOpenBranches(any(), any()) } returns
            BranchesOuterClass.QueryResult_IEnumerable_BranchInformationResponse.newBuilder()
                .setIsAuthorized(true)
                .addData(information(status = BranchesOuterClass.BranchStatus.Expiring))
                .addData(information(kind = BranchesOuterClass.BranchKind.Rehearsal, name = "Staging"))
                .build()

        val open = branches.getOpen(simulation)

        assertEquals(listOf(simulation), open.map { it.name })
        assertEquals(BranchStatus.Expiring, open.single().status)
    }

    @Test
    fun `renewing a branch renews it by name and id and describes it afterwards`() = runBlocking {
        val request = slot<BranchesOuterClass.RenewBranchRequest>()
        coEvery { stub.renewBranch(capture(request), any()) } returns accepted
        branchIsReadBack(information(status = BranchesOuterClass.BranchStatus.Expired))
        val branch = branches.get(simulation, simulationId)!!
        branchIsReadBack(information(status = BranchesOuterClass.BranchStatus.Active))

        val renewed = branch.renew()

        assertEquals("Simulation", request.captured.name)
        assertEquals("sim-1", request.captured.id)
        assertEquals(BranchStatus.Active, renewed.status)
    }

    @Test
    fun `merging a branch merges the chosen events`() = runBlocking {
        val request = slot<BranchesOuterClass.MergeBranchRequest>()
        coEvery { stub.mergeBranch(capture(request), any()) } returns accepted
        branchIsReadBack()
        val branch = branches.get(simulation, simulationId)!!
        branchIsReadBack(information(status = BranchesOuterClass.BranchStatus.Merged))

        val merged = branch.merge(listOf(EventSequenceNumber(43), EventSequenceNumber(45)))

        assertEquals(listOf(43L, 45L), request.captured.sequenceNumbersList)
        assertEquals(BranchStatus.Merged, merged.status)
    }

    @Test
    fun `registering a rehearsal sends its merge setting`() = runBlocking {
        val request = slot<BranchesOuterClass.RegisterRehearsalRequest>()
        coEvery { stub.registerRehearsal(capture(request), any()) } returns accepted

        branches.registerRehearsal(RehearsalName("Staging"), allowMerge = true)

        assertEquals("Staging", request.captured.rehearsal)
        assertEquals(true, request.captured.allowMerge)
    }

    @Test
    fun `a rehearsal is opened as its lowercased namespace, without a branch`() {
        val store = branches.forRehearsal(RehearsalName("Staging"))

        assertSame(scopedStore, store)
        assertEquals(listOf<Pair<String, BranchName?>>("default~staging" to null), opened)
    }

    @Test
    fun `a branch is opened as the namespace the kernel reported, with its name`() = runBlocking {
        branchIsReadBack()

        val store = branches.get(simulation, simulationId)!!.getEventStore()

        assertSame(scopedStore, store)
        assertEquals(listOf<Pair<String, BranchName?>>("default~main~abcdefghij" to simulation), opened)
    }

    @Test
    fun `a rehearsal cannot be opened from an event store no client created`() {
        opener = null

        assertThrows<BranchesNotSupported> { branches.forRehearsal(RehearsalName("Staging")) }
    }
}
