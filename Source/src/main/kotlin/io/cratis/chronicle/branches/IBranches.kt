// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventSequenceNumber

/**
 * The rehearsals and branches of the namespace an event store is connected to.
 */
interface IBranches {
    /**
     * Registers a rehearsal the application declared, with its merge setting.
     *
     * @param rehearsal The [RehearsalName].
     * @param allowMerge Whether the rehearsal may be merged into production; off unless the application opts in.
     */
    suspend fun registerRehearsal(rehearsal: RehearsalName, allowMerge: Boolean = false)

    /**
     * Starts a branch of production.
     *
     * @param name The [BranchName]: what kind of work the branch holds.
     * @param id The [BranchId] to get the branch back by later.
     * @param lease The required [BranchLease]; there is no default.
     * @param tags Optional tags to find the branch by.
     * @return The started [IBranch].
     * @throws InvalidBranchLease The lease is not usable.
     */
    suspend fun start(name: BranchName, id: BranchId, lease: BranchLease, tags: List<String> = emptyList()): IBranch

    /**
     * Starts a branch of a rehearsal.
     *
     * @param name The [BranchName]: what kind of work the branch holds.
     * @param id The [BranchId] to get the branch back by later.
     * @param rehearsal The [RehearsalName] to start the branch from.
     * @param lease The required [BranchLease]; there is no default.
     * @param tags Optional tags to find the branch by.
     * @return The started [IBranch].
     * @throws InvalidBranchLease The lease is not usable.
     */
    suspend fun start(
        name: BranchName,
        id: BranchId,
        rehearsal: RehearsalName,
        lease: BranchLease,
        tags: List<String> = emptyList(),
    ): IBranch

    /**
     * Gets a branch by its name and identifier.
     *
     * @param name The [BranchName].
     * @param id The [BranchId].
     * @return The [IBranch], or `null` if there is none.
     */
    suspend fun get(name: BranchName, id: BranchId): IBranch?

    /**
     * Gets the open branches with a name.
     *
     * @param name The [BranchName].
     * @return The branches with the name that are active, expiring or expired.
     */
    suspend fun getOpen(name: BranchName): List<IBranch>

    /**
     * Gets the event store as seen from within a rehearsal: appends go to the rehearsal and read models read the
     * rehearsal over production. The first append registers the rehearsal when the application has not registered it.
     *
     * @param rehearsal The [RehearsalName].
     * @return The [IEventStore] of the rehearsal.
     * @throws BranchesNotSupported The event store was not created by a Chronicle client.
     */
    fun forRehearsal(rehearsal: RehearsalName): IEventStore

    /**
     * Merges a rehearsal into production, which deletes the rehearsal. Only a rehearsal registered to allow merging can
     * be merged; its next use starts it again, fresh and empty.
     *
     * Merging appends the rehearsal's events to production with a reference to the event each came from and never
     * changes what production already has. It is rejected as a whole when production changed an event source after
     * the rehearsal last saw it.
     *
     * @param rehearsal The [RehearsalName].
     * @param events The sequence numbers of the events in the rehearsal's event log to merge; empty merges every event
     *   of every event sequence.
     */
    suspend fun mergeRehearsal(rehearsal: RehearsalName, events: List<EventSequenceNumber> = emptyList())

    companion object {
        /** The branches of an event store that does not support them: every operation throws [BranchesNotSupported]. */
        @JvmField
        val unsupported: IBranches = UnsupportedBranches
    }
}
