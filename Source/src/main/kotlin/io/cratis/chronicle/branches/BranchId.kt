// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import java.util.UUID

/**
 * The identifier of a branch, supplied by the application and unique among the branches with the same [BranchName].
 *
 * @param value The identifier.
 */
data class BranchId(val value: String) {
    /**
     * Creates the identifier from a [UUID].
     *
     * @param value The [UUID] to identify the branch by.
     */
    constructor(value: UUID) : this(value.toString())

    override fun toString(): String = value
}
