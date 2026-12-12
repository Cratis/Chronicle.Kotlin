// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.java

import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchLease
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.BranchStatus
import io.cratis.chronicle.branches.IBranch
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import java.time.OffsetDateTime
import kotlinx.coroutines.runBlocking

/**
 * A handle to a branch, for Java, without the coroutines.
 *
 * Like [IBranch], it describes the branch as it was when the handle was obtained; [renew], [discard] and [merge] return
 * a handle describing it afterwards.
 *
 * @param branch The branch to forward to.
 */
class BlockingBranch(private val branch: IBranch) {

    /** The suspending branch underneath. */
    fun unwrap(): IBranch = branch

    /** What kind of work the branch holds. */
    val name: BranchName get() = branch.name

    /** The identifier the application supplied. */
    val id: BranchId get() = branch.id

    /** What the branch was started from: `Main` or the name of a rehearsal. */
    val origin: String get() = branch.origin

    /** The sequence number of the origin's event log tail when the branch was started. */
    val forkPoint: Long get() = branch.forkPoint.value

    /** The tags the branch was given. */
    val tags: List<String> get() = branch.tags

    /** The lease the branch lives by. */
    val lease: BranchLease get() = branch.lease

    /** Where the branch is in its lifetime. */
    val status: BranchStatus get() = branch.status

    /** When the branch was started, or `null` when the kernel did not say. */
    val started: OffsetDateTime? get() = branch.started

    /** When the lease runs out, or `null` when the kernel did not say. */
    val leaseExpires: OffsetDateTime? get() = branch.leaseExpires

    /** The namespace the branch is addressed as. */
    val namespace: String get() = branch.namespace

    /** Renews the lease, which also makes an expired branch writable again. */
    fun renew(): BlockingBranch = BlockingBranch(runBlocking { branch.renew() })

    /** Discards the branch on purpose. */
    fun discard(): BlockingBranch = BlockingBranch(runBlocking { branch.discard() })

    /**
     * Merges the branch into its origin, which ends it.
     *
     * @param events The sequence numbers of the events in the branch's event log to merge; empty merges every event.
     */
    @JvmOverloads
    fun merge(events: List<Long> = emptyList()): BlockingBranch =
        BlockingBranch(runBlocking { branch.merge(events.map(::EventSequenceNumber)) })

    /**
     * The event store as seen from within the branch: appends go to the branch and read models read the branch over
     * its origin. Only reactors annotated with `@RunsInBranch` for the name of the branch run in it.
     */
    fun getEventStore(): BlockingEventStore = BlockingEventStore(branch.getEventStore())

    override fun toString(): String = branch.toString()
}
