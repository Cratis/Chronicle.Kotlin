// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.common.AttributesBuilder

/**
 * The attributes each kind of span carries: the names of the Cratis convention, and for one more minor
 * release the `chronicle.*` names they replace, so dashboards keep working while they are moved.
 * No event source id and no exception message is ever among them.
 */
internal object TelemetryAttributes {
    private fun string(name: String) = AttributeKey.stringKey(name)
    private fun long(name: String) = AttributeKey.longKey(name)

    private val eventSequenceId = string(WellKnownTelemetryNames.EVENT_SEQUENCE_ID)
    private val eventStore = string(WellKnownTelemetryNames.EVENT_STORE)
    private val namespace = string(WellKnownTelemetryNames.NAMESPACE)
    private val eventTypeId = string(WellKnownTelemetryNames.EVENT_TYPE_ID)
    private val eventTypeGeneration = long(WellKnownTelemetryNames.EVENT_TYPE_GENERATION)
    private val eventSourceType = string(WellKnownTelemetryNames.EVENT_SOURCE_TYPE)
    private val eventCount = long(WellKnownTelemetryNames.EVENT_COUNT)
    private val observerId = string(WellKnownTelemetryNames.OBSERVER_ID)
    private val observerType = string(WellKnownTelemetryNames.OBSERVER_TYPE)
    private val sequenceNumber = long(WellKnownTelemetryNames.SEQUENCE_NUMBER)
    private val replay = AttributeKey.booleanKey(WellKnownTelemetryNames.REPLAY)

    private val legacyEventType = string("chronicle.event_type")
    private val legacyEventSequenceId = string("chronicle.event_sequence_id")
    private val legacyEventStore = string("chronicle.event_store")
    private val legacyNamespace = string("chronicle.namespace")
    private val legacyObserverId = string("chronicle.observer_id")
    private val legacySequenceNumber = long("chronicle.sequence_number")
    private val legacyEventCount = long("chronicle.event_count")
    private val legacyIsReplay = AttributeKey.booleanKey("chronicle.is_replay")

    private fun AttributesBuilder.where(sequence: String, store: String, ns: String) = apply {
        put(eventSequenceId, sequence).put(legacyEventSequenceId, sequence)
        put(eventStore, store).put(legacyEventStore, store)
        put(namespace, ns).put(legacyNamespace, ns)
    }

    /** A single event being appended, compensated or scheduled. */
    fun append(sequence: String, store: String, ns: String, eventType: String, generation: Int, sourceType: String?): Attributes =
        Attributes.builder().where(sequence, store, ns)
            .put(eventTypeId, eventType).put(legacyEventType, eventType)
            .put(eventTypeGeneration, generation.toLong())
            .apply { if (!sourceType.isNullOrBlank()) put(eventSourceType, sourceType) }
            .build()

    /** A batch, which may span many event types, so it has a count instead. */
    fun appendMany(sequence: String, store: String, ns: String, count: Int): Attributes =
        Attributes.builder().where(sequence, store, ns)
            .put(eventCount, count.toLong()).put(legacyEventCount, count.toLong())
            .build()

    /** One event handed to a reactor or reducer. */
    fun observation(
        isReactor: Boolean,
        observer: String,
        sequence: String,
        eventType: String,
        generation: Int,
        sourceType: String?,
        number: Long,
        isReplay: Boolean
    ): Attributes = Attributes.builder()
        .put(observerType, if (isReactor) "reactor" else "reducer")
        .put(observerId, observer).put(legacyObserverId, observer)
        .put(eventSequenceId, sequence).put(legacyEventSequenceId, sequence)
        .put(eventTypeId, eventType).put(legacyEventType, eventType)
        .put(eventTypeGeneration, generation.toLong())
        .apply { if (!sourceType.isNullOrBlank()) put(eventSourceType, sourceType) }
        .put(sequenceNumber, number).put(legacySequenceNumber, number)
        .put(replay, isReplay).put(legacyIsReplay, isReplay)
        .build()

    /** A batch handed to a reactor or reducer. */
    fun observationBatch(isReactor: Boolean, observer: String, sequence: String, count: Int): Attributes = Attributes.builder()
        .put(observerType, if (isReactor) "reactor" else "reducer")
        .put(observerId, observer).put(legacyObserverId, observer)
        .put(eventSequenceId, sequence).put(legacyEventSequenceId, sequence)
        .put(eventCount, count.toLong()).put(legacyEventCount, count.toLong())
        .build()
}
