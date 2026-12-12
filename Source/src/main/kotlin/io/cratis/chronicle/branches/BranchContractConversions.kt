// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import Cratis.Chronicle.Contracts.Branches.BranchesOuterClass
import bcl.Bcl
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import java.time.Duration
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

private const val TICKS_PER_SECOND = 10_000_000L
private const val NANOS_PER_TICK = 100L

/** Converts a [Duration] to a .NET `TimeSpan` as the kernel reads it, in ticks. */
internal fun Duration.toTimeSpan(): Bcl.TimeSpan = Bcl.TimeSpan.newBuilder()
    .setValue(Math.addExact(Math.multiplyExact(seconds, TICKS_PER_SECOND), nano / NANOS_PER_TICK))
    .setScale(Bcl.TimeSpanScale.TICKS)
    .build()

/** Converts a .NET `TimeSpan` in any of the scales protobuf-net writes to a [Duration]. */
internal fun Bcl.TimeSpan.toDuration(): Duration = when (scale) {
    Bcl.TimeSpanScale.DAYS -> Duration.ofDays(value)
    Bcl.TimeSpanScale.HOURS -> Duration.ofHours(value)
    Bcl.TimeSpanScale.MINUTES -> Duration.ofMinutes(value)
    Bcl.TimeSpanScale.SECONDS -> Duration.ofSeconds(value)
    Bcl.TimeSpanScale.MILLISECONDS -> Duration.ofMillis(value)
    Bcl.TimeSpanScale.MINMAX -> ticksToDuration(if (value < 0) Long.MIN_VALUE else Long.MAX_VALUE)
    else -> ticksToDuration(value)
}

private fun ticksToDuration(ticks: Long): Duration =
    Duration.ofSeconds(Math.floorDiv(ticks, TICKS_PER_SECOND), Math.floorMod(ticks, TICKS_PER_SECOND) * NANOS_PER_TICK)

/** Reads a date and time the kernel sent, or `null` when it sent none or one that cannot be read. */
internal fun BranchesOuterClass.SerializableDateTimeOffset.toOffsetDateTime(): OffsetDateTime? =
    value.takeIf { it.isNotBlank() }?.let {
        try {
            OffsetDateTime.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }

/** Throws [ChronicleCommandRejected] when the kernel refused a branch command. */
internal fun BranchesOuterClass.CommandResult.ensureSuccess(operation: String) =
    ensureSuccess(operation, isAuthorized, exceptionMessagesList, validationResultsList)

/** Returns the branch the kernel answered with, or throws [ChronicleCommandRejected] when it refused the query. */
internal fun BranchesOuterClass.QueryResult_BranchInformationResponse.ensureSuccess(
    operation: String,
): BranchesOuterClass.BranchInformationResponse? {
    ensureSuccess(operation, isAuthorized, exceptionMessagesList, validationResultsList)
    return if (hasData()) data else null
}

/** Returns the branches the kernel answered with, or throws [ChronicleCommandRejected] when it refused the query. */
internal fun BranchesOuterClass.QueryResult_IEnumerable_BranchInformationResponse.ensureSuccess(
    operation: String,
): List<BranchesOuterClass.BranchInformationResponse> {
    ensureSuccess(operation, isAuthorized, exceptionMessagesList, validationResultsList)
    return dataList
}

private fun ensureSuccess(
    operation: String,
    isAuthorized: Boolean,
    exceptionMessages: List<String>,
    validationResults: List<BranchesOuterClass.ValidationResult>,
) {
    if (!isAuthorized) throw ChronicleCommandRejected(operation, "not authorized")
    if (exceptionMessages.isNotEmpty()) throw ChronicleCommandRejected(operation, exceptionMessages.joinToString("; "))
    if (validationResults.isNotEmpty()) {
        throw ChronicleCommandRejected(operation, validationResults.joinToString("; ") { it.message })
    }
}
