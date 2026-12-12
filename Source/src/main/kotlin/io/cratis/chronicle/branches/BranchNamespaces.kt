// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import java.util.Locale

/**
 * The rules for the namespaces rehearsals and branches are addressed as.
 *
 * The kernel keeps a rehearsal or branch as a namespace of its own: `{namespace}~{rehearsal}` for a rehearsal and
 * `{namespace}~{main or rehearsal}~{branch}` for a branch. The kernel reports the namespace of a branch; the namespace of
 * a rehearsal follows from its name, lowercased.
 */
internal object BranchNamespaces {
    /** The separator between a namespace and its rehearsal and branch. */
    const val SEPARATOR: Char = '~'

    /**
     * The namespace a rehearsal of [namespace] is addressed as.
     *
     * @param namespace The namespace the rehearsal belongs to.
     * @param rehearsal The [RehearsalName].
     */
    fun forRehearsal(namespace: String, rehearsal: RehearsalName): String =
        "$namespace$SEPARATOR${rehearsal.value.lowercase(Locale.ROOT)}"

    /**
     * Whether [namespace] addresses a branch, of production or of a rehearsal.
     *
     * @param namespace The namespace to check.
     */
    fun isBranch(namespace: String): Boolean = namespace.split(SEPARATOR).size == BRANCH_SEGMENTS

    private const val BRANCH_SEGMENTS = 3
}
