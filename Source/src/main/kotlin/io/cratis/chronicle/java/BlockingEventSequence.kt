// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.java

import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.eventSequences.AppendResult
import io.cratis.chronicle.eventSequences.AppendedEvent
import io.cratis.chronicle.eventSequences.CancelScheduledAppendResult
import io.cratis.chronicle.eventSequences.CompensateOptions
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScope
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.IEventSequence
import io.cratis.chronicle.eventSequences.RedactionReason
import io.cratis.chronicle.eventSequences.ScheduleAppendOptions
import io.cratis.chronicle.eventSequences.ScheduleAppendResult
import io.cratis.chronicle.eventSequences.ScheduledAppend
import io.cratis.chronicle.eventSequences.ScheduledAppendState
import io.cratis.chronicle.imports.ImportId
import io.cratis.chronicle.imports.ImportOptions
import io.cratis.chronicle.imports.ImportProgress
import io.cratis.chronicle.imports.ImportResult
import io.cratis.fundamentals.concepts.ConceptAs
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Flow as JdkFlow
import java.util.function.Consumer
import java.util.stream.Stream
import kotlin.reflect.KClass
import kotlin.streams.asSequence
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.future.future
import kotlinx.coroutines.jdk9.asFlow
import kotlinx.coroutines.runBlocking

/**
 * An event sequence for Java, without the coroutines.
 *
 * Every method here is the suspending one on [IEventSequence] with the waiting done for you, so a
 * Java caller writes `eventLog.append("employee-1", new EmployeeHired(...))` rather than assembling
 * a continuation by hand.
 *
 * Each call blocks the calling thread until the kernel answers. That is what a Java caller almost
 * always wants - a controller method, a `main`, a scheduled job - but it does mean these must not be
 * called from inside a coroutine. Kotlin callers should use [IEventSequence] directly.
 *
 * @param sequence The sequence to forward to.
 */
class BlockingEventSequence(private val sequence: IEventSequence) {

    /** The suspending sequence underneath, for anything this does not cover. */
    fun unwrap(): IEventSequence = sequence

    /** The identifier of the sequence. */
    val id: String get() = sequence.id.value

    /**
     * Appends [event] against [eventSourceId].
     *
     * @param eventSourceId The event source the event belongs to.
     * @param event The event. Its class must carry `@EventType`.
     * @return What the kernel made of it, including any constraint violation.
     */
    @JvmOverloads
    fun append(eventSourceId: String, event: Any, options: AppendOptions? = null): AppendResult =
        runBlocking { sequence.append(eventSourceId, event, options) }

    /**
     * Appends [event] against the event source named by the typed [eventSourceId].
     *
     * @param eventSourceId The typed event source the event belongs to.
     * @param event The event. Its class must carry `@EventType`.
     * @return What the kernel made of it, including any constraint violation.
     */
    @JvmOverloads
    fun append(eventSourceId: ConceptAs<String>, event: Any, options: AppendOptions? = null): AppendResult =
        append(eventSourceId.value(), event, options)

    /** Appends [events] against [eventSourceId] as one atomic batch. */
    @JvmOverloads
    fun appendMany(
        eventSourceId: String,
        events: List<Any>,
        options: AppendOptions? = null
    ): List<AppendResult> = runBlocking { sequence.appendMany(eventSourceId, events, options) }

    /** Appends [events] against the typed [eventSourceId] as one atomic batch. */
    @JvmOverloads
    fun appendMany(
        eventSourceId: ConceptAs<String>,
        events: List<Any>,
        options: AppendOptions? = null
    ): List<AppendResult> = appendMany(eventSourceId.value(), events, options)

    /** Appends [events], each naming its own event source, as one atomic batch. */
    fun appendMany(events: List<EventForEventSourceId>): List<AppendResult> =
        runBlocking { sequence.appendMany(events) }

    /** Whether the sequence holds any event for [eventSourceId]. */
    fun hasEventsFor(eventSourceId: String): Boolean = runBlocking { sequence.hasEventsFor(eventSourceId) }

    /** Whether the sequence holds any event for the typed [eventSourceId]. */
    fun hasEventsFor(eventSourceId: ConceptAs<String>): Boolean = hasEventsFor(eventSourceId.value())

    /** The position of the last event in the sequence, or in [eventSourceId] when given. */
    @JvmOverloads
    fun getTailSequenceNumber(eventSourceId: String? = null): Long =
        runBlocking { sequence.getTailSequenceNumber(eventSourceId).value }

    /** The position of the last event in the typed [eventSourceId]. */
    fun getTailSequenceNumber(eventSourceId: ConceptAs<String>): Long =
        getTailSequenceNumber(eventSourceId.value())

    /** The position the next append will land at. */
    fun getNextSequenceNumber(): Long = runBlocking { sequence.getNextSequenceNumber().value }

    /** The events of [eventTypes] appended for [eventSourceId]. */
    fun getForEventSourceIdAndEventTypes(
        eventSourceId: String,
        vararg eventTypes: Class<*>
    ): List<AppendedEvent> = runBlocking {
        sequence.getForEventSourceIdAndEventTypes(eventSourceId, eventTypes.map { it.kotlin })
    }

    /** The events of [eventTypes] appended for the typed [eventSourceId]. */
    fun getForEventSourceIdAndEventTypes(
        eventSourceId: ConceptAs<String>,
        vararg eventTypes: Class<*>
    ): List<AppendedEvent> = getForEventSourceIdAndEventTypes(eventSourceId.value(), *eventTypes)

    /** The events from [sequenceNumber] onwards. */
    @JvmOverloads
    fun getFromSequenceNumber(sequenceNumber: Long, eventSourceId: String? = null): List<AppendedEvent> =
        runBlocking { sequence.getFromSequenceNumber(EventSequenceNumber(sequenceNumber), eventSourceId) }

    /**
     * Appends [event] as a compensation for the event at [compensationFor]. The event goes to the event
     * source, stream and subject of the event being compensated.
     *
     * @param compensationFor The sequence number of the event to compensate for.
     * @param event The compensating event. Its class must carry `@EventType` and `@CompensationFor`.
     * @return What the kernel made of it. A rejection is reported in the result's errors.
     */
    @JvmOverloads
    fun compensate(compensationFor: Long, event: Any, options: CompensateOptions? = null): AppendResult =
        runBlocking { sequence.compensate(EventSequenceNumber(compensationFor), event, options) }

    /** Whether the connected kernel can store and deliver scheduled appends. */
    val supportsScheduledAppends: Boolean
        get() = sequence.supportsScheduledAppends

    /**
     * Schedules [event] to be appended to [eventSourceId] when it is due: the kernel stores the intent durably and
     * appends the event then. [key] names the intent and is unique in the event sequence; scheduling a pending key
     * replaces it.
     *
     * @throws io.cratis.chronicle.eventSequences.ScheduledAppendsNotSupported if the kernel does not support it.
     */
    @JvmOverloads
    fun scheduleAppend(
        key: String,
        due: java.time.Instant,
        eventSourceId: String,
        event: Any,
        options: ScheduleAppendOptions? = null
    ): ScheduleAppendResult = runBlocking { sequence.scheduleAppend(key, due, eventSourceId, event, options) }

    /**
     * Appends [events] and schedules [schedules] in one commit: they exist together or not at all. A refused event,
     * a refused schedule or a key being delivered right now refuses the whole call, and nothing is appended or
     * scheduled.
     *
     * @throws io.cratis.chronicle.eventSequences.ScheduledAppendsNotSupported if the kernel does not advertise the
     * `append-with-schedules` capability; nothing is sent.
     */
    @JvmOverloads
    fun appendManyWithSchedules(
        events: List<EventForEventSourceId>,
        schedules: List<io.cratis.chronicle.eventSequences.ScheduledEvent>,
        concurrencyScopes: Map<String, ConcurrencyScope> = emptyMap(),
        correlationId: UUID? = null
    ): io.cratis.chronicle.eventSequences.AppendManyWithSchedulesResult =
        runBlocking { sequence.appendManyWithSchedules(events, schedules, concurrencyScopes, correlationId) }

    /** Cancels the pending scheduled append named [key], so its event is never appended. */
    fun cancelScheduledAppend(key: String): CancelScheduledAppendResult =
        runBlocking { sequence.cancelScheduledAppend(key) }

    /** Gets the scheduled append named [key], or `null` when there is none. */
    fun getScheduledAppend(key: String): ScheduledAppend? = runBlocking { sequence.getScheduledAppend(key) }

    /** Gets the scheduled appends, earliest due first, optionally of one event source and state. */
    @JvmOverloads
    fun getScheduledAppends(
        eventSourceId: String? = null,
        state: ScheduledAppendState? = null,
        limit: Int? = null
    ): List<ScheduledAppend> = runBlocking { sequence.getScheduledAppends(eventSourceId, state, limit) }

    /** Redacts the event at [sequenceNumber]. */
    fun redact(sequenceNumber: Long, reason: String) {
        runBlocking { sequence.redact(EventSequenceNumber(sequenceNumber), RedactionReason(reason)) }
    }

    /** Redacts every event appended for [eventSourceId], or only those of [eventTypes]. */
    fun redactForEventSource(eventSourceId: String, reason: String, vararg eventTypes: Class<*>) {
        runBlocking {
            sequence.redactForEventSource(
                eventSourceId,
                RedactionReason(reason),
                eventTypes.map { it.kotlin as KClass<*> }
            )
        }
    }

    /** Redacts every event appended for the typed [eventSourceId], or only those of [eventTypes]. */
    fun redactForEventSource(eventSourceId: ConceptAs<String>, reason: String, vararg eventTypes: Class<*>) {
        redactForEventSource(eventSourceId.value(), reason, *eventTypes)
    }

    /**
     * Copies every event of [sourceId] onto [targetId] as a kernel job, or only those of [eventTypes].
     * Returns the id of the started job.
     */
    fun copyForEventSource(sourceId: String, targetId: String, vararg eventTypes: Class<*>): String =
        runBlocking { sequence.copyForEventSource(sourceId, targetId, eventTypes.map { it.kotlin }) }

    /** Copies every event of the typed [sourceId] onto [targetId] as a kernel job, or only those of [eventTypes]. */
    fun copyForEventSource(sourceId: ConceptAs<String>, targetId: ConceptAs<String>, vararg eventTypes: Class<*>): String =
        copyForEventSource(sourceId.value(), targetId.value(), *eventTypes)

    /**
     * Imports events from a reactive publisher in bulk, without blocking: the publisher is read as
     * chunks are sent, every event is validated before any is committed, and the commit runs on the
     * kernel. Cancelling the future stops reading; nothing staged is committed.
     *
     * Unlike the rest of this class, this does not block - an import can run for a long time - and is
     * named `importEvents` because `import` is reserved in Java.
     *
     * @param events The events, in the order they are to be committed.
     * @param options The [ImportOptions].
     * @param onProgress Receives the progress the kernel reports while the import runs.
     * @return The [ImportResult], once committed unless [ImportOptions.waitForCommit] is false.
     */
    @JvmOverloads
    fun importEvents(
        events: JdkFlow.Publisher<EventForEventSourceId>,
        options: ImportOptions = ImportOptions.default,
        onProgress: Consumer<ImportProgress>? = null,
    ): CompletableFuture<ImportResult> =
        futures.future { sequence.import(events.asFlow(), options, onProgress?.toCollector()) }

    /**
     * Imports events from a stream in bulk, without blocking, reading it lazily as chunks are sent. The
     * stream is closed afterwards. Otherwise the same as the publisher overload.
     *
     * @param events The events, in the order they are to be committed.
     * @param options The [ImportOptions].
     * @param onProgress Receives the progress the kernel reports while the import runs.
     * @return The [ImportResult].
     */
    @JvmOverloads
    fun importEvents(
        events: Stream<EventForEventSourceId>,
        options: ImportOptions = ImportOptions.default,
        onProgress: Consumer<ImportProgress>? = null,
    ): CompletableFuture<ImportResult> =
        futures.future { events.use { sequence.import(it.asSequence(), options, onProgress?.toCollector()) } }

    /**
     * Begins an import session, for producers that are not one stream.
     *
     * @param options The [ImportOptions].
     * @return The session.
     */
    @JvmOverloads
    fun beginImport(options: ImportOptions = ImportOptions.default): CompletableFuture<JavaEventImport> =
        futures.future { JavaEventImport(sequence.beginImport(options)) }

    /**
     * Reattaches to an import session that is still staging.
     *
     * @param importId The import to reattach to.
     * @param options The [ImportOptions].
     * @return The session, continuing after the events the kernel acknowledged.
     */
    @JvmOverloads
    fun beginImport(importId: ImportId, options: ImportOptions = ImportOptions.default): CompletableFuture<JavaEventImport> =
        futures.future { JavaEventImport(sequence.beginImport(importId, options)) }

    private val futures: CoroutineScope get() = CoroutineScope(Dispatchers.IO)

    private fun Consumer<ImportProgress>.toCollector(): FlowCollector<ImportProgress> = FlowCollector { accept(it) }
}
