// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * A rehearsal name starts with a letter, holds at most 32 letters, digits and dashes, is never `Production` or `Main`
 * and is compared ignoring case.
 */
class RehearsalNameTests {

    @ParameterizedTest
    @ValueSource(strings = ["Staging", "a", "Partner-Sandbox-2", "Abcdefghijklmnopqrstuvwxyz012345"])
    fun `a name following the rules is a rehearsal name`(name: String) {
        assertEquals(name, RehearsalName(name).value)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "2nd", "-staging", "with space", "under_score", "Abcdefghijklmnopqrstuvwxyz0123456"])
    fun `a name breaking the rules is refused`(name: String) {
        assertThrows<InvalidRehearsalName> { RehearsalName(name) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["Production", "production", "MAIN", "main"])
    fun `production and main are never rehearsal names, in any case`(name: String) {
        assertThrows<InvalidRehearsalName> { RehearsalName(name) }
    }

    @Test
    fun `names differing only in case are the same rehearsal`() {
        assertEquals(RehearsalName("Staging"), RehearsalName("staging"))
        assertEquals(RehearsalName("Staging").hashCode(), RehearsalName("STAGING").hashCode())
    }
}
