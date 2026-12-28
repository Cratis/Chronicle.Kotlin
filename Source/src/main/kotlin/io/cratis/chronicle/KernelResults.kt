// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import io.cratis.chronicle.eventSequences.ChronicleCommandRejected

private val startupLogger = System.getLogger("io.cratis.chronicle.registration")

/** Logs a kernel refusal of work the client does on its own while starting, so that startup goes on. */
internal inline fun warnIfRefused(register: () -> Unit) {
    try {
        register()
    } catch (refused: ChronicleCommandRejected) {
        warnRefused(refused)
    }
}

internal fun warnRefused(refused: ChronicleCommandRejected) =
    startupLogger.log(System.Logger.Level.WARNING, "${refused.message}. Startup continues.")

/**
 * Throws [ChronicleCommandRejected] unless the kernel reports the command or query as successful.
 *
 * The generated contracts repeat the result envelope per proto file, so its parts are passed separately.
 */
internal fun refuseUnsuccessful(
    operation: String,
    isAuthorized: Boolean,
    authorizationFailureReason: String,
    exceptionMessages: List<String>,
    validationMessages: List<String>
) {
    if (!isAuthorized) throw ChronicleCommandRejected(operation, authorizationFailureReason.ifEmpty { "not authorized" })
    val messages = exceptionMessages + validationMessages
    if (messages.isNotEmpty()) {
        throw ChronicleCommandRejected(operation, messages.joinToString("; ")).apply {
            isInvalidRequest = exceptionMessages.isEmpty()
        }
    }
}
