// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * Where a branch is in its lifetime.
 */
enum class BranchStatus {
    /** The branch is in use and its lease is not close to running out. */
    Active,

    /** The lease is close to running out; the branch is still writable. */
    Expiring,

    /** The lease ran out. The branch is read-only and can still be renewed or merged until the grace period ends. */
    Expired,

    /** The branch was merged into its origin and has ended. */
    Merged,

    /** The branch was discarded on purpose and has ended. */
    Discarded,

    /** The grace period after expiry ran out and the branch's data was removed. */
    Purged;

    /** Whether the branch is still open: active, expiring or expired within its grace period. */
    val isOpen: Boolean get() = this == Active || this == Expiring || this == Expired
}
