// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.eventSequences

/**
 * Thrown when the kernel rejects a command outright - unauthorized, found invalid, or failed with an
 * unhandled exception - rather than returning a normal, checkable result such as a constraint or
 * concurrency violation on [AppendResult].
 */
class ChronicleCommandRejected(operation: String, reason: String) :
    RuntimeException("Chronicle rejected '$operation': $reason") {
    /**
     * Whether the kernel found the request itself invalid, as opposed to refusing or failing to carry it out.
     *
     * A property rather than a constructor parameter, because Java callers can see an internal constructor.
     */
    @get:JvmSynthetic
    @set:JvmSynthetic
    internal var isInvalidRequest: Boolean = false
}
