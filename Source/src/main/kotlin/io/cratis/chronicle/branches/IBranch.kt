// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import java.time.OffsetDateTime

/**
 * A handle to a branch: a copy of production or of a rehearsal, started at runtime and held by a lease.
 *
 * A handle describes the branch as it was when the handle was obtained; [renew], [discard] and [merge] return a handle
 * describing it afterwards.
 */
interface IBranch {
    /** The [BranchName]: what kind of work the branch holds. */
    val name: BranchName

    /** The [BranchId] the application supplied. */
    val id: BranchId

    /** What the branch was started from: `Main` or the name of a rehearsal. */
    val origin: String

    /** The sequence number of the origin's event log tail when the branch was started. */
    val forkPoint: EventSequenceNumber

    /** The tags the branch was given. */
    val tags: List<String>

    /** The [BranchLease] the branch lives by. */
    val lease: BranchLease

    /** The [BranchStatus]. */
    val status: BranchStatus

    /** When the branch was started, or `null` when the kernel did not say. */
    val started: OffsetDateTime?

    /** When the lease runs out, or `null` when the kernel did not say. */
    val leaseExpires: OffsetDateTime?

    /** The namespace the branch is addressed as. */
    val namespace: String

    /**
     * Renews the lease, which also makes an expired branch writable again.
     *
     * @return A handle describing the renewed branch.
     */
    suspend fun renew(): IBranch

    /**
     * Discards the branch on purpose.
     *
     * @return A handle describing the discarded branch.
     */
    suspend fun discard(): IBranch

    /**
     * Merges the branch into its origin, which ends it. An expired branch can still be merged within its grace period.
     *
     * Merging appends the branch's events to its origin with a reference to the event each came from and never changes
     * what the origin already has. It is rejected as a whole when the origin changed an event source after the branch
     * last saw it.
     *
     * @param events The sequence numbers of the events in the branch's event log to merge; empty merges every event of
     *   every event sequence.
     * @return A handle describing the merged branch.
     */
    suspend fun merge(events: List<EventSequenceNumber> = emptyList()): IBranch

    /**
     * Gets the event store as seen from within the branch: its event log and other event sequences append to the
     * branch, and its read models read the branch's own read models over those of its origin.
     *
     * Only reactors annotated with [RunsInBranch] for the name of the branch run in it.
     *
     * @return The [IEventStore] of the branch.
     * @throws BranchesNotSupported The event store the branch belongs to was not created by a Chronicle client.
     */
    fun getEventStore(): IEventStore
}
