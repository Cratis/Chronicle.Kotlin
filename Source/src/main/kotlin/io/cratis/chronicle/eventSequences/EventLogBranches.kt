// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

@file:JvmName("EventLogBranches")

package io.cratis.chronicle.eventSequences

import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchLease
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.BranchesNotSupported
import io.cratis.chronicle.branches.IBranch

/**
 * Starts a branch of the event log: a snapshot of it at this point that the application can work in and later merge or
 * discard. The branch covers every event sequence of the namespace, not only the event log.
 *
 * The same as `eventStore.branches.start(name, id, lease, tags)`.
 *
 * @param name The [BranchName], a classifier shared by branches of the same kind.
 * @param id The [BranchId] identifying this branch among those with the name.
 * @param lease The [BranchLease] the branch lives by; required.
 * @param tags Optional tags to find the branch by.
 * @return The started [IBranch].
 * @throws BranchesNotSupported The event log does not belong to an event store created by a Chronicle client.
 * @throws io.cratis.chronicle.branches.InvalidBranchLease The lease is not usable.
 */
suspend fun IEventLog.branch(
    name: BranchName,
    id: BranchId,
    lease: BranchLease,
    tags: List<String> = emptyList(),
): IBranch = ((this as? EventLog)?.branches ?: throw BranchesNotSupported()).start(name, id, lease, tags)
