// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import java.time.Duration

/**
 * The lease a branch is held by.
 *
 * Both parts are required: there is no default and no upper limit, because only the application knows how long its work
 * needs. A branch is warned about during the last fifth of its lease, is read-only once the lease ran out, and can still
 * be renewed or merged until the grace period ends; then it is purged.
 *
 * @param duration How long the branch lives after it was started or last renewed.
 * @param gracePeriod How long an expired branch stays, read-only, before it is purged.
 */
data class BranchLease(val duration: Duration, val gracePeriod: Duration) {
    /** Whether both the duration and the grace period are positive, which starting a branch requires. */
    val isValid: Boolean get() = duration > Duration.ZERO && gracePeriod > Duration.ZERO

    /**
     * Ensures the lease can start a branch.
     *
     * @return The same lease, for chaining.
     * @throws InvalidBranchLease The duration or the grace period is not positive.
     */
    fun ensureValid(): BranchLease = if (isValid) this else throw InvalidBranchLease(this)
}
