// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventSequenceNumber

/** The [IBranches] of an event store implementation that predates, or opts out of, rehearsals and branches. */
internal object UnsupportedBranches : IBranches {
    override suspend fun registerRehearsal(rehearsal: RehearsalName, allowMerge: Boolean) = throw BranchesNotSupported()

    override suspend fun start(name: BranchName, id: BranchId, lease: BranchLease, tags: List<String>): IBranch =
        throw BranchesNotSupported()

    override suspend fun start(
        name: BranchName,
        id: BranchId,
        rehearsal: RehearsalName,
        lease: BranchLease,
        tags: List<String>,
    ): IBranch = throw BranchesNotSupported()

    override suspend fun get(name: BranchName, id: BranchId): IBranch? = throw BranchesNotSupported()

    override suspend fun getOpen(name: BranchName): List<IBranch> = throw BranchesNotSupported()

    override fun forRehearsal(rehearsal: RehearsalName): IEventStore = throw BranchesNotSupported()

    override suspend fun mergeRehearsal(rehearsal: RehearsalName, events: List<EventSequenceNumber>) =
        throw BranchesNotSupported()
}
