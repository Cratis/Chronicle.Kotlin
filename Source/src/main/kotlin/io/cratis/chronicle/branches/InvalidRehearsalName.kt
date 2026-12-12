// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

/**
 * Thrown when a rehearsal name does not follow the rules for rehearsal names.
 *
 * @param name The name that was refused.
 */
class InvalidRehearsalName(name: String) : IllegalArgumentException(
    "'$name' is not a valid rehearsal name. It must start with a letter, hold at most 32 letters, digits and '-', " +
        "and cannot be 'Production' or 'Main'."
)
