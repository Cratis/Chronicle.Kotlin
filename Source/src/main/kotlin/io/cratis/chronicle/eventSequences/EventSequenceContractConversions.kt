// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.eventSequences

import Cratis.Chronicle.Contracts.Sequences.Sequences
import bcl.Bcl
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScope
import io.cratis.chronicle.events.EventTypeDescriptor
import io.cratis.chronicle.identity.Identity as ChronicleIdentity
import io.cratis.chronicle.refuseUnsuccessful
import java.time.Instant
import java.time.format.DateTimeFormatter

// Extension functions for proto conversion and command/query envelope unwrapping.

@JvmSynthetic
internal fun Instant.toContractsDateTimeOffset(): Sequences.SerializableDateTimeOffset =
    Sequences.SerializableDateTimeOffset.newBuilder()
        .setValue(DateTimeFormatter.ISO_INSTANT.format(this))
        .build()

@JvmSynthetic
internal fun EventTypeDescriptor.toContractsEventType(): Sequences.EventType =
    Sequences.EventType.newBuilder()
        .setId(id.value)
        .setGeneration(generation.value)
        .setTombstone(tombstone)
        .build()

@JvmSynthetic
internal fun Sequences.ConstraintViolation.toClient(): ConstraintViolation = ConstraintViolation(
    constraintId = constraintName,
    message = message,
    details = detailsMap.toMap()
)

@JvmSynthetic
internal fun Sequences.ConcurrencyViolation.toClient(): io.cratis.chronicle.eventSequences.concurrency.ConcurrencyViolation =
    io.cratis.chronicle.eventSequences.concurrency.ConcurrencyViolation(
        eventSourceId = eventSourceId,
        expectedSequenceNumber = EventSequenceNumber(expectedSequenceNumber),
        actualSequenceNumber = EventSequenceNumber(actualSequenceNumber)
    )

@JvmSynthetic
internal fun ConcurrencyScope.toContract(): Sequences.ConcurrencyScope {
    val scope = this
    return Sequences.ConcurrencyScope.newBuilder().apply {
        this.sequenceNumber = scope.sequenceNumber.value
        this.eventSourceId = scope.eventSourceId
        scope.eventStreamType?.let { this.eventStreamType = it }
        scope.eventStreamId?.let { this.eventStreamId = it }
        scope.eventSourceType?.let { this.eventSourceType = it }
        addAllEventTypes(scope.eventTypes.map { it.toContractsEventType() })
        this.expectsNoMatchingEvent = scope.expectsNoMatchingEvent
    }.build()
}

@JvmSynthetic
internal fun io.cratis.chronicle.auditing.Causation.toContractsCausation(): Sequences.Causation =
    Sequences.Causation.newBuilder()
        .setOccurred(
            Sequences.SerializableDateTimeOffset.newBuilder()
                .setValue(DateTimeFormatter.ISO_INSTANT.format(timestamp))
                .build()
        )
        .setType(type.name)
        .putAllProperties(properties)
        .build()

@JvmSynthetic
internal fun ChronicleIdentity.toContractsIdentity(): Sequences.Identity {
    val builder = Sequences.Identity.newBuilder()
        .setSubject(subject)
        .setName(name)
        .setUserName(userName)
    onBehalfOf?.let { builder.setOnBehalfOf(it.toContractsIdentity()) }
    return builder.build()
}

// -------------------------------------------------------------------------
// Command/query envelope unwrapping
// -------------------------------------------------------------------------
//
// A successful envelope always carries its Response/Data - the wire type only marks it optional
// because protobuf gives every singular message field a technically-absent state.

@JvmSynthetic
internal fun Sequences.CommandResult.ensureSuccess(operation: String) =
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })

@JvmSynthetic
internal fun Sequences.CommandResult_AppendResponse.ensureSuccess(operation: String): Sequences.AppendResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

@JvmSynthetic
internal fun Sequences.CommandResult_AppendManyResponse.ensureSuccess(operation: String): Sequences.AppendManyResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

@JvmSynthetic
internal fun Sequences.CommandResult_CompleteStreamResponse.ensureSuccess(operation: String): Sequences.CompleteStreamResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

@JvmSynthetic
internal fun Sequences.CommandResult_Guid.ensureSuccess(operation: String): Bcl.Guid {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

@JvmSynthetic
internal fun Sequences.QueryResult_EventSourceEventsResponse.ensureSuccess(operation: String): Sequences.EventSourceEventsResponse {
    refuseUnsuccessful(operation, isAuthorized, "", exceptionMessagesList, validationResultsList.map { it.message })
    return data
}

@JvmSynthetic
internal fun Sequences.QueryResult_EventSequenceTailResponse.ensureSuccess(operation: String): Sequences.EventSequenceTailResponse {
    refuseUnsuccessful(operation, isAuthorized, "", exceptionMessagesList, validationResultsList.map { it.message })
    return data
}

@JvmSynthetic
internal fun Sequences.QueryResult_IEnumerable_AppendedEventResponse.ensureSuccess(operation: String): Sequences.QueryResult_IEnumerable_AppendedEventResponse {
    refuseUnsuccessful(operation, isAuthorized, "", exceptionMessagesList, validationResultsList.map { it.message })
    return this
}

@JvmSynthetic
internal fun Sequences.CommandResult_ScheduleAppendResponse.ensureSuccess(operation: String): Sequences.ScheduleAppendResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

@JvmSynthetic
internal fun Sequences.CommandResult_CancelScheduledAppendResponse.ensureSuccess(operation: String): Sequences.CancelScheduledAppendResponse {
    refuseUnsuccessful(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList, validationResultsList.map { it.message })
    return response
}

@JvmSynthetic
internal fun Sequences.QueryResult_ScheduledAppendSnapshotResponse.ensureSuccess(operation: String): Sequences.ScheduledAppendSnapshotResponse? {
    refuseUnsuccessful(operation, isAuthorized, "", exceptionMessagesList, validationResultsList.map { it.message })
    return if (hasData()) data else null
}

@JvmSynthetic
internal fun Sequences.QueryResult_IEnumerable_ScheduledAppendSnapshotResponse.ensureSuccess(operation: String): List<Sequences.ScheduledAppendSnapshotResponse> {
    refuseUnsuccessful(operation, isAuthorized, "", exceptionMessagesList, validationResultsList.map { it.message })
    return dataList
}

@JvmSynthetic
internal fun Sequences.ScheduleAppendResult.toClient(): ScheduleAppendResult = ScheduleAppendResult(
    status = when (status) {
        Sequences.ScheduleAppendStatus.Scheduled -> ScheduleAppendStatus.SCHEDULED
        Sequences.ScheduleAppendStatus.AlreadyScheduled -> ScheduleAppendStatus.ALREADY_SCHEDULED
        Sequences.ScheduleAppendStatus.SCHEDULE_APPEND_STATUS_Delivering -> ScheduleAppendStatus.DELIVERING
        else -> ScheduleAppendStatus.REJECTED
    },
    revision = revision,
    errors = errorsList.toList()
)

@JvmSynthetic
internal fun Sequences.ScheduleAppendResponse.toClient(): ScheduleAppendResult = ScheduleAppendResult(
    status = when (status) {
        Sequences.ScheduleAppendStatus.Scheduled -> ScheduleAppendStatus.SCHEDULED
        Sequences.ScheduleAppendStatus.AlreadyScheduled -> ScheduleAppendStatus.ALREADY_SCHEDULED
        Sequences.ScheduleAppendStatus.SCHEDULE_APPEND_STATUS_Delivering -> ScheduleAppendStatus.DELIVERING
        else -> ScheduleAppendStatus.REJECTED
    },
    revision = revision,
    errors = errorsList.toList()
)

@JvmSynthetic
internal fun Sequences.CancelScheduledAppendResponse.toClient(): CancelScheduledAppendResult = CancelScheduledAppendResult(
    when (status) {
        Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Cancelled -> CancelScheduledAppendStatus.CANCELLED
        Sequences.CancelScheduledAppendStatus.NotFound -> CancelScheduledAppendStatus.NOT_FOUND
        Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Delivered -> CancelScheduledAppendStatus.DELIVERED
        Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Delivering -> CancelScheduledAppendStatus.DELIVERING
        Sequences.CancelScheduledAppendStatus.CANCEL_SCHEDULED_APPEND_STATUS_Failed -> CancelScheduledAppendStatus.FAILED
        else -> CancelScheduledAppendStatus.ALREADY_CANCELLED
    }
)

@JvmSynthetic
internal fun Sequences.ScheduledAppendSnapshotResponse.toClient(): ScheduledAppend {
    val clientState = when (state) {
        Sequences.ScheduledAppendState.SCHEDULED_APPEND_STATE_Pending -> ScheduledAppendState.PENDING
        Sequences.ScheduledAppendState.SCHEDULED_APPEND_STATE_Delivering -> ScheduledAppendState.DELIVERING
        Sequences.ScheduledAppendState.SCHEDULED_APPEND_STATE_Delivered -> ScheduledAppendState.DELIVERED
        Sequences.ScheduledAppendState.SCHEDULED_APPEND_STATE_Cancelled -> ScheduledAppendState.CANCELLED
        else -> ScheduledAppendState.FAILED
    }
    return ScheduledAppend(
        key = key,
        revision = revision,
        eventSourceId = eventSourceId,
        eventType = eventType,
        due = if (hasDue()) due.value.toInstantOrNull() else null,
        state = clientState,
        scheduledAt = if (hasScheduledAt()) scheduledAt.value.toInstantOrNull() else null,
        attempts = attempts,
        nextAttempt = if (hasNextAttempt()) nextAttempt.value.toInstantOrNull() else null,
        endedAt = if (hasEndedAt()) endedAt.value.toInstantOrNull() else null,
        // The wire carries an absent sequence number as zero; only a delivered schedule has one.
        sequenceNumber = if (clientState == ScheduledAppendState.DELIVERED) EventSequenceNumber(sequenceNumber) else null,
        lastError = lastError.ifEmpty { null }
    )
}

@JvmSynthetic
internal fun ScheduledAppendState?.toContractFilter(): Sequences.ScheduledAppendStateFilter = when (this) {
    null -> Sequences.ScheduledAppendStateFilter.Any
    ScheduledAppendState.PENDING -> Sequences.ScheduledAppendStateFilter.SCHEDULED_APPEND_STATE_FILTER_Pending
    ScheduledAppendState.DELIVERING -> Sequences.ScheduledAppendStateFilter.SCHEDULED_APPEND_STATE_FILTER_Delivering
    ScheduledAppendState.DELIVERED -> Sequences.ScheduledAppendStateFilter.SCHEDULED_APPEND_STATE_FILTER_Delivered
    ScheduledAppendState.CANCELLED -> Sequences.ScheduledAppendStateFilter.SCHEDULED_APPEND_STATE_FILTER_Cancelled
    ScheduledAppendState.FAILED -> Sequences.ScheduledAppendStateFilter.SCHEDULED_APPEND_STATE_FILTER_Failed
}

private fun String.toInstantOrNull(): Instant? =
    if (isEmpty()) null else runCatching { java.time.OffsetDateTime.parse(this).toInstant() }.getOrNull()
