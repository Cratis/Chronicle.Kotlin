// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import java.util.Locale

/**
 * The name of a rehearsal: a stage inside the production deployment with its own isolated data.
 *
 * Its absence means production, so `Production` is never a rehearsal name, and neither is `Main`. A name starts with a
 * letter and holds at most 32 letters, digits and dashes. Names are compared ignoring case, so `Staging` and `staging`
 * are the same rehearsal.
 *
 * @param value The name.
 * @throws InvalidRehearsalName The name does not follow the rules for rehearsal names.
 */
class RehearsalName(val value: String) {
    init {
        if (!isValid(value)) throw InvalidRehearsalName(value)
    }

    override fun equals(other: Any?): Boolean = other is RehearsalName && value.equals(other.value, ignoreCase = true)

    override fun hashCode(): Int = value.lowercase(Locale.ROOT).hashCode()

    override fun toString(): String = value

    companion object {
        /** The pattern every rehearsal name must match. */
        const val PATTERN: String = "^[A-Za-z][A-Za-z0-9-]{0,31}$"

        /** The names no rehearsal can have, compared ignoring case. */
        @JvmField
        val reservedNames: List<String> = listOf("Production", "Main")

        private val nameRegex = Regex(PATTERN)

        /**
         * Checks whether [value] is a valid rehearsal name.
         *
         * @param value The value to check.
         * @return `true` if it is a valid rehearsal name.
         */
        @JvmStatic
        fun isValid(value: String?): Boolean =
            value != null &&
                nameRegex.matches(value) &&
                reservedNames.none { it.equals(value, ignoreCase = true) }
    }
}
