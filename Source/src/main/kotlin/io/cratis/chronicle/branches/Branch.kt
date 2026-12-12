// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import Cratis.Chronicle.Contracts.Branches.BranchesOuterClass
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import java.time.OffsetDateTime

/**
 * Implements [IBranch] from the description the kernel gave of a branch.
 *
 * @param branches The [Branches] the branch belongs to.
 * @param information The description the kernel gave.
 */
internal class Branch(
    private val branches: Branches,
    information: BranchesOuterClass.BranchInformationResponse,
) : IBranch {
    override val name: BranchName = BranchName(information.name)
    override val id: BranchId = BranchId(information.id)
    override val origin: String = information.origin
    override val forkPoint: EventSequenceNumber = EventSequenceNumber(information.forkPoint)
    override val tags: List<String> = information.tagsList.toList()
    override val lease: BranchLease = BranchLease(information.leaseDuration.toDuration(), information.gracePeriod.toDuration())
    override val status: BranchStatus = information.status.toClient()
    override val started: OffsetDateTime? = information.started.toOffsetDateTime()
    override val leaseExpires: OffsetDateTime? = information.leaseExpires.toOffsetDateTime()
    override val namespace: String = information.namespace

    override suspend fun renew(): IBranch = branches.renew(name, id)

    override suspend fun discard(): IBranch = branches.discard(name, id)

    override suspend fun merge(events: List<EventSequenceNumber>): IBranch = branches.merge(name, id, events)

    override fun getEventStore(): IEventStore = branches.open(namespace, name)

    override fun toString(): String = "$name/$id ($status)"
}

private fun BranchesOuterClass.BranchStatus.toClient(): BranchStatus = when (this) {
    BranchesOuterClass.BranchStatus.Active -> BranchStatus.Active
    BranchesOuterClass.BranchStatus.Expiring -> BranchStatus.Expiring
    BranchesOuterClass.BranchStatus.Expired -> BranchStatus.Expired
    BranchesOuterClass.BranchStatus.Merged -> BranchStatus.Merged
    BranchesOuterClass.BranchStatus.Discarded -> BranchStatus.Discarded
    BranchesOuterClass.BranchStatus.Purged -> BranchStatus.Purged
    BranchesOuterClass.BranchStatus.UNRECOGNIZED -> throw IllegalStateException("The kernel reported a branch status this client does not know")
}
