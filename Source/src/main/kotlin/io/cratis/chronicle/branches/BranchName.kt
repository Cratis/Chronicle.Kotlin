// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * The name of a branch: the classifier saying what kind of work it holds, such as `Simulation`.
 *
 * Branches of the same kind share a name and are told apart by their [BranchId].
 *
 * @param value The name.
 */
data class BranchName(val value: String) {
    override fun toString(): String = value
}
