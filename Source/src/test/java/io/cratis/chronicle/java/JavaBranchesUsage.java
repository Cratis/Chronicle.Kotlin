// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.java;

import io.cratis.chronicle.branches.BranchId;
import io.cratis.chronicle.branches.BranchLease;
import io.cratis.chronicle.branches.BranchName;
import io.cratis.chronicle.branches.BranchReference;
import io.cratis.chronicle.branches.RehearsalName;
import io.cratis.chronicle.branches.RunsInBranch;
import io.cratis.chronicle.events.EventContext;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

/** Compiled Java use of rehearsals and branches, asserted by the Kotlin specifications. */
public final class JavaBranchesUsage {
    private JavaBranchesUsage() {
    }

    /** A reactor opting in to two branch names from Java. */
    @RunsInBranch(name = "Simulation")
    @RunsInBranch(name = "Forecast")
    public static final class JavaQuoteCalculator {
    }

    /** Registers a rehearsal, starts a branch of it and merges two of its events. */
    public static BlockingBranch startAndMerge(BlockingBranches branches, UUID simulationId) {
        branches.registerRehearsal(new RehearsalName("Staging"), true);
        var lease = new BranchLease(Duration.ofDays(2), Duration.ofDays(7));
        var branch = branches.start(
            new BranchName("Simulation"), new BranchId(simulationId), new RehearsalName("Staging"), lease, List.of("what-if"));
        return branch.merge(List.of(branch.getForkPoint() + 1, branch.getForkPoint() + 3));
    }

    /** What a reactor written in Java reads from the context of an event appended in a rehearsal and branch. */
    public static String describe(EventContext context) {
        RehearsalName rehearsal = context.getRehearsal();
        BranchReference branch = context.getBranch();
        return (rehearsal == null ? "production" : rehearsal.getValue())
            + (branch == null ? "" : "/" + branch.getName().getValue() + "/" + branch.getId().getValue());
    }
}
