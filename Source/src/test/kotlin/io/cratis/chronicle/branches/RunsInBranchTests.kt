// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private class Notifier

@RunsInBranch("Simulation")
@RunsInBranch("Forecast")
private class QuoteCalculator

/**
 * Reactors run in production and in rehearsals, but a branch is for trying things out without effects: only the
 * reactors that opted in for the name of a branch run in it.
 */
class RunsInBranchTests {

    private val simulation = BranchName("Simulation")

    @Test
    fun `every reactor runs in production`() {
        assertTrue(reactorRunsIn("default", null, Notifier::class))
    }

    @Test
    fun `every reactor runs in a rehearsal`() {
        assertTrue(reactorRunsIn("default~staging", null, Notifier::class))
    }

    @Test
    fun `a reactor that did not opt in does not run in a branch`() {
        assertFalse(reactorRunsIn("default~main~abcdefghij", simulation, Notifier::class))
    }

    @Test
    fun `a reactor runs in every branch name it opted in for`() {
        assertTrue(reactorRunsIn("default~main~abcdefghij", simulation, QuoteCalculator::class))
        assertTrue(reactorRunsIn("default~staging~abcdefghij", BranchName("Forecast"), QuoteCalculator::class))
    }

    @Test
    fun `a reactor does not run in a branch with another name`() {
        assertFalse(reactorRunsIn("default~main~abcdefghij", BranchName("Audit"), QuoteCalculator::class))
    }

    @Test
    fun `no reactor runs in a branch whose name is not known`() {
        assertFalse(reactorRunsIn("default~main~abcdefghij", null, QuoteCalculator::class))
    }
}
