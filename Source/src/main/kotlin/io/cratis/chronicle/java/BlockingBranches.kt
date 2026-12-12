// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.java

import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchLease
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.IBranches
import io.cratis.chronicle.branches.RehearsalName
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import kotlinx.coroutines.runBlocking

/**
 * The rehearsals and branches of an event store's namespace, for Java, without the coroutines.
 *
 * ```java
 * var lease = new BranchLease(Duration.ofDays(2), Duration.ofDays(7));
 * var branch = store.getBranches().start(new BranchName("Simulation"), new BranchId(simulationId), lease);
 * var simulation = branch.getEventStore();
 * ```
 *
 * @param branches The branches to forward to.
 */
class BlockingBranches(private val branches: IBranches) {

    /** The suspending branches underneath. */
    fun unwrap(): IBranches = branches

    /**
     * Registers a rehearsal the application declared, with its merge setting.
     *
     * @param rehearsal The rehearsal.
     * @param allowMerge Whether the rehearsal may be merged into production; off unless the application opts in.
     */
    @JvmOverloads
    fun registerRehearsal(rehearsal: RehearsalName, allowMerge: Boolean = false) {
        runBlocking { branches.registerRehearsal(rehearsal, allowMerge) }
    }

    /**
     * Starts a branch of production.
     *
     * @param name What kind of work the branch holds.
     * @param id The identifier to get the branch back by later.
     * @param lease The required lease; there is no default.
     * @param tags Optional tags to find the branch by.
     */
    @JvmOverloads
    fun start(name: BranchName, id: BranchId, lease: BranchLease, tags: List<String> = emptyList()): BlockingBranch =
        BlockingBranch(runBlocking { branches.start(name, id, lease, tags) })

    /**
     * Starts a branch of a rehearsal.
     *
     * @param name What kind of work the branch holds.
     * @param id The identifier to get the branch back by later.
     * @param rehearsal The rehearsal to start the branch from.
     * @param lease The required lease; there is no default.
     * @param tags Optional tags to find the branch by.
     */
    @JvmOverloads
    fun start(
        name: BranchName,
        id: BranchId,
        rehearsal: RehearsalName,
        lease: BranchLease,
        tags: List<String> = emptyList(),
    ): BlockingBranch = BlockingBranch(runBlocking { branches.start(name, id, rehearsal, lease, tags) })

    /**
     * The branch with [name] and [id], or `null` if there is none.
     *
     * @param name The name of the branch.
     * @param id The identifier of the branch.
     */
    fun get(name: BranchName, id: BranchId): BlockingBranch? = runBlocking { branches.get(name, id) }?.let(::BlockingBranch)

    /**
     * The branches with [name] that are active, expiring or expired.
     *
     * @param name The name of the branches.
     */
    fun getOpen(name: BranchName): List<BlockingBranch> = runBlocking { branches.getOpen(name) }.map(::BlockingBranch)

    /**
     * The event store as seen from within a rehearsal: appends go to the rehearsal and read models read the rehearsal
     * over production.
     *
     * @param rehearsal The rehearsal.
     */
    fun forRehearsal(rehearsal: RehearsalName): BlockingEventStore = BlockingEventStore(branches.forRehearsal(rehearsal))

    /**
     * Merges a rehearsal into production, which deletes the rehearsal. Only a rehearsal registered to allow merging can
     * be merged.
     *
     * @param rehearsal The rehearsal.
     * @param events The sequence numbers of the events in the rehearsal's event log to merge; empty merges every event.
     */
    @JvmOverloads
    fun mergeRehearsal(rehearsal: RehearsalName, events: List<Long> = emptyList()) {
        runBlocking { branches.mergeRehearsal(rehearsal, events.map(::EventSequenceNumber)) }
    }
}
