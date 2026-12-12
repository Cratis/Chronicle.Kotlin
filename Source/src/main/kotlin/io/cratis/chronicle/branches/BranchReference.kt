// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * A reference to a branch: its name and the identifier the application supplied.
 *
 * @param name The [BranchName].
 * @param id The [BranchId].
 */
data class BranchReference(val name: BranchName, val id: BranchId)
