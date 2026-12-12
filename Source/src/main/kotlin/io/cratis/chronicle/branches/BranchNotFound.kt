// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * Thrown when a branch the kernel just changed cannot be read back.
 *
 * @param name The [BranchName].
 * @param id The [BranchId].
 */
class BranchNotFound(name: BranchName, id: BranchId) : IllegalStateException(
    "There is no branch named '$name' with id '$id'."
)
