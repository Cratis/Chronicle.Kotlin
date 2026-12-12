// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * Optional capability of an [io.cratis.chronicle.IEventStore]: it keeps rehearsals and branches.
 *
 * It is a separate interface, rather than a member of `IEventStore`, so that event store implementations written before
 * rehearsals and branches existed keep compiling and linking unchanged. [io.cratis.chronicle.EventStore] implements it;
 * reach the branches through the `IEventStore.branches` extension, which reports [IBranches.unsupported] for a store
 * without it.
 */
interface IBranchesCapability {
    /** The rehearsals and branches of the namespace the event store is connected to. */
    val branches: IBranches
}
