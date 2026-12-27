// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import io.cratis.chronicle.eventSequences.ChronicleCommandRejected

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
    if (messages.isNotEmpty()) throw ChronicleCommandRejected(operation, messages.joinToString("; "))
}
