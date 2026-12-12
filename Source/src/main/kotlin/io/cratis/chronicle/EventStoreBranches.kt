// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

@file:JvmName("EventStoreBranches")

package io.cratis.chronicle

import io.cratis.chronicle.branches.IBranches
import io.cratis.chronicle.branches.IBranchesCapability

/**
 * The rehearsals and branches of this event store's namespace, or [IBranches.unsupported] when the implementation
 * predates them and does not implement [IBranchesCapability].
 */
val IEventStore.branches: IBranches
    get() = (this as? IBranchesCapability)?.branches ?: IBranches.unsupported
