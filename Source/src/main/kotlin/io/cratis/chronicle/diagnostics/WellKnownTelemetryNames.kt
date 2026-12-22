// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

/**
 * The names the client reports under the shared Cratis OpenTelemetry convention: the instrumentation
 * scope, the spans, the attributes and the span events. Use them to subscribe to or query Chronicle
 * client telemetry without copying string literals.
 */
object WellKnownTelemetryNames {
    /** The instrumentation scope every client span is reported under. */
    const val SCOPE: String = "Cratis.Chronicle.Client"

    /** Span: appending one event. */
    const val APPEND: String = "cratis.chronicle.client.event_sequence.append"

    /** Span: appending a batch of events. */
    const val APPEND_MANY: String = "cratis.chronicle.client.event_sequence.append_many"

    /** Span: appending a compensating event. */
    const val COMPENSATE: String = "cratis.chronicle.client.event_sequence.compensate"

    /** Span: scheduling an event to be appended when it is due. */
    const val SCHEDULE_APPEND: String = "cratis.chronicle.client.event_sequence.schedule_append"

    /** Span: a reactor handling an event or a batch. */
    const val REACTOR_HANDLE: String = "cratis.chronicle.client.reactor.handle"

    /** Span: a reducer folding an event or a batch. */
    const val REDUCER_HANDLE: String = "cratis.chronicle.client.reducer.handle"

    /** Attribute: the correlation id of the operation. */
    const val CORRELATION_ID: String = "cratis.correlation_id"

    /** Attribute: the name of the event store. */
    const val EVENT_STORE: String = "cratis.event_store.name"

    /** Attribute: the namespace within the event store. */
    const val NAMESPACE: String = "cratis.event_store.namespace"

    /** Attribute: the id of the event sequence. */
    const val EVENT_SEQUENCE_ID: String = "cratis.event_sequence.id"

    /** Attribute: the position of an event in its sequence. */
    const val SEQUENCE_NUMBER: String = "cratis.event_sequence.number"

    /** Attribute: the id of the event type. */
    const val EVENT_TYPE_ID: String = "cratis.event_type.id"

    /** Attribute: the generation of the event type. */
    const val EVENT_TYPE_GENERATION: String = "cratis.event_type.generation"

    /** Attribute: the type of the event source, when it has one. */
    const val EVENT_SOURCE_TYPE: String = "cratis.event_source.type"

    /** Attribute: how many events a batch carries. */
    const val EVENT_COUNT: String = "cratis.event.count"

    /** Attribute: the id of the observer. */
    const val OBSERVER_ID: String = "cratis.observer.id"

    /** Attribute: the kind of observer, `reactor` or `reducer`. */
    const val OBSERVER_TYPE: String = "cratis.observer.type"

    /** Attribute: whether the event arrived as part of a replay. */
    const val REPLAY: String = "cratis.replay"

    /** Attribute: the outcome of an event sequence operation. */
    const val APPEND_OUTCOME: String = "cratis.chronicle.event_sequence.outcome"

    /** Attribute: the outcome of an observer invocation. */
    const val OBSERVER_OUTCOME: String = "cratis.chronicle.observer.outcome"

    /** Attribute: the type of error a failed operation ended with. */
    const val ERROR_TYPE: String = "error.type"

    /** Attribute: the class of the exception, the only exception detail ever recorded. */
    const val EXCEPTION_TYPE: String = "exception.type"

    /** Span event: a failure. */
    const val EXCEPTION_EVENT: String = "exception"

    /** Span event: the outcome of the operation. */
    const val OUTCOME_EVENT: String = "outcome"
}
