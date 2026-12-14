// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.eventSequences

import io.cratis.chronicle.auditing.Causation
import java.time.Instant
import java.util.UUID

/** The capability a kernel advertises when it can store and deliver scheduled appends. */
const val SCHEDULED_APPENDS_CAPABILITY: String = "scheduled-appends"

/** The capability a kernel advertises when it commits scheduled appends together with the events of an append. */
const val APPEND_WITH_SCHEDULES_CAPABILITY: String = "append-with-schedules"

/**
 * An event to append when it is due, committed together with the events of
 * [IEventSequence.appendManyWithSchedules] or not at all.
 *
 * @property key The key of the schedule, unique in the event sequence. A pending schedule of the same key is
 *   replaced; the same content again changes nothing.
 * @property due When the event is appended. A time in the past is appended as soon as the kernel delivers it.
 * @property event The event to append, routed as any event of an append is. Its idempotency key is not used:
 *   the kernel appends it once by the key of the schedule.
 */
data class ScheduledEvent(
    val key: String,
    val due: Instant,
    val event: EventForEventSourceId
)

/**
 * The result of appending events together with scheduled appends.
 *
 * @property events The append result of each event, in order. Not successful when the append or a schedule was refused.
 * @property schedules What happened to each scheduled append, in order. Empty when the append was refused.
 */
data class AppendManyWithSchedulesResult(
    val events: List<AppendResult>,
    val schedules: List<ScheduleAppendResult>
) {
    /** Whether the events were appended and the schedules made. */
    val isSuccess: Boolean
        get() = events.all { it.isSuccess }

    /**
     * Why the append was refused, when it was. Starts with `SchedulesRefused` when a schedule was refused, or
     * `SchedulesDelivering` when a key is being delivered right now; retry the latter. Nothing was appended or
     * scheduled.
     */
    val errors: List<AppendError>
        get() = events.firstOrNull()?.errors ?: emptyList()
}

/** The outcome of scheduling an append. */
enum class ScheduleAppendStatus {
    /** A new schedule, or a new revision that replaced a pending one. */
    SCHEDULED,

    /** The same content is already pending for the key; nothing changed. */
    ALREADY_SCHEDULED,

    /** The key is being delivered right now and cannot be replaced; try again afterwards. */
    DELIVERING,

    /** The event cannot be scheduled. See [ScheduleAppendResult.errors]. */
    REJECTED
}

/**
 * The result of scheduling an append.
 *
 * @property status The outcome.
 * @property revision The revision now stored for the key. Zero when the append was rejected.
 * @property errors Why the append was rejected, when it was.
 */
data class ScheduleAppendResult(
    val status: ScheduleAppendStatus,
    val revision: Long,
    val errors: List<String> = emptyList()
) {
    /** Whether the event will be appended when it is due: scheduled now, or already. */
    val isScheduled: Boolean
        get() = status == ScheduleAppendStatus.SCHEDULED || status == ScheduleAppendStatus.ALREADY_SCHEDULED
}

/** The outcome of cancelling a scheduled append. */
enum class CancelScheduledAppendStatus {
    /** The pending schedule was cancelled and its event will never be appended. */
    CANCELLED,

    /** There is no schedule for the key. */
    NOT_FOUND,

    /** The event is already in the event sequence, so the schedule cannot be cancelled. */
    DELIVERED,

    /** The schedule is being delivered right now; it is too late to cancel it. */
    DELIVERING,

    /** Delivery was refused until its attempts ran out. */
    FAILED,

    /** The schedule was already cancelled. */
    ALREADY_CANCELLED
}

/**
 * The result of cancelling a scheduled append.
 *
 * @property status The outcome.
 */
data class CancelScheduledAppendResult(val status: CancelScheduledAppendStatus) {
    /** Whether the schedule is guaranteed never to append its event: cancelled now or earlier. */
    val isCancelled: Boolean
        get() = status == CancelScheduledAppendStatus.CANCELLED || status == CancelScheduledAppendStatus.ALREADY_CANCELLED
}

/** The state of a scheduled append. */
enum class ScheduledAppendState {
    /** Waiting for its due time. Only a pending schedule can be replaced or cancelled. */
    PENDING,

    /** The kernel is appending the event. */
    DELIVERING,

    /** The event was appended. */
    DELIVERED,

    /** Cancelled before it was delivered. The event was never appended. */
    CANCELLED,

    /** Delivery was refused until its attempts ran out. Scheduling the same key again replaces it. */
    FAILED
}

/**
 * The state of a scheduled append.
 *
 * @property key The key of the schedule.
 * @property revision The revision of the key; it increases each time the key is scheduled again.
 * @property eventSourceId The event source the event is appended to.
 * @property eventType The event type, as its identifier and generation.
 * @property due When the event is due to be appended.
 * @property state The state.
 * @property scheduledAt When this revision was scheduled.
 * @property attempts The deliveries that were refused.
 * @property nextAttempt When delivery is tried next, while it is pending.
 * @property endedAt When it was delivered, cancelled or failed.
 * @property sequenceNumber The sequence number the event got, once delivered.
 * @property lastError The most recent refusal.
 */
data class ScheduledAppend(
    val key: String,
    val revision: Long,
    val eventSourceId: String,
    val eventType: String,
    val due: Instant?,
    val state: ScheduledAppendState,
    val scheduledAt: Instant?,
    val attempts: Int,
    val nextAttempt: Instant?,
    val endedAt: Instant?,
    val sequenceNumber: EventSequenceNumber?,
    val lastError: String?
)

/**
 * Options for scheduling an append. Routing and metadata are as for an ordinary append.
 *
 * @property correlationId The correlation identifier. Defaults to the current one.
 * @property tags The tags of the event.
 * @property occurred When the event occurred. Without it the event occurred when it was due.
 * @property subject The subject of the event. Defaults to the event source id.
 * @property eventSourceType The event source type.
 * @property eventStreamType The event stream type.
 * @property eventStreamId The event stream identifier.
 * @property causation Causation to record, in addition to the current chain.
 */
data class ScheduleAppendOptions @JvmOverloads constructor(
    val correlationId: UUID? = null,
    val tags: List<String> = emptyList(),
    val occurred: Instant? = null,
    val subject: String? = null,
    val eventSourceType: String? = null,
    val eventStreamType: String? = null,
    val eventStreamId: String? = null,
    val causation: List<Causation> = emptyList()
)

/** Thrown when the connected kernel, or this event sequence, does not support scheduled appends. Nothing was scheduled. */
class ScheduledAppendsNotSupported private constructor(message: String) : UnsupportedOperationException(message) {
    /** The kernel does not advertise the `scheduled-appends` capability (it needs Chronicle 19.244.0 or later). */
    constructor() : this("The Chronicle kernel does not support scheduled appends (it needs 19.244.0 or later). Nothing was scheduled.")

    /** The event sequence implementation does not support scheduled appends. */
    constructor(implementation: Class<*>) : this("Event sequence implementation '${implementation.name}' does not support scheduled appends. Nothing was scheduled.")
}
