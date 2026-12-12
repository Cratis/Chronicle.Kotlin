// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * Thrown when rehearsals and branches are used through an event store implementation that does not support them: one
 * that does not implement [IBranchesCapability], or one that was not created by a Chronicle client and so cannot open
 * the event store of a rehearsal or branch.
 */
class BranchesNotSupported : UnsupportedOperationException(
    "This event store implementation does not support rehearsals and branches; it must be an event store created by a " +
        "Chronicle client."
)
