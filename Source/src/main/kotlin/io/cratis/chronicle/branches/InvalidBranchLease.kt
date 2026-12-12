// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * Thrown when a branch lease has a duration or a grace period that is not positive.
 *
 * @param lease The [BranchLease] that was refused.
 */
class InvalidBranchLease(lease: BranchLease) : IllegalArgumentException(
    "A branch lease needs a positive duration and grace period; got ${lease.duration} and ${lease.gracePeriod}."
)
