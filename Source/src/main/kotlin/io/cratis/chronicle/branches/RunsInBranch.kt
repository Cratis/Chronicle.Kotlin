// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import kotlin.reflect.KClass

/**
 * Opts a reactor in to running in every branch with a given name.
 *
 * Reactors run in rehearsals like they run in production, but a branch is for trying things out without effects, so no
 * reactor runs in a branch unless it opts in for the name of the branch. Add the annotation once per branch name.
 *
 * @param name The name of the branches the reactor runs in.
 */
@Repeatable
@MustBeDocumented
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS)
annotation class RunsInBranch(val name: String)

/**
 * Whether a reactor of [reactorType] runs in the event store of [namespace]: everywhere but in a branch, and in a branch
 * only when it opted in, through [RunsInBranch], for the name of the branch.
 *
 * @param namespace The namespace of the event store.
 * @param branch The name of the branch the event store was opened as, or `null` when it was not opened as one.
 * @param reactorType The type of the reactor.
 */
internal fun reactorRunsIn(namespace: String, branch: BranchName?, reactorType: KClass<*>): Boolean =
    !BranchNamespaces.isBranch(namespace) ||
        (branch != null && reactorType.java.getAnnotationsByType(RunsInBranch::class.java).any { it.name == branch.value })
