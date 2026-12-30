// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.java

import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import Cratis.Chronicle.Contracts.Jobs.JobsOuterClass
import Cratis.Chronicle.Contracts.Observation.EventStoreSubscriptions.ObservationEventstoresubscriptions
import Cratis.Chronicle.Contracts.Observation.Webhooks.ObservationWebhooks
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.auditing.CausationManager
import io.cratis.chronicle.auditing.CausationType
import io.cratis.chronicle.compliance.IComplianceService
import io.cratis.chronicle.eventSequences.AppendedEvent
import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.eventSequences.AppendResult
import io.cratis.chronicle.eventSequences.CompleteStreamResult
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.eventSequences.ITransactionalEventSequence
import io.cratis.chronicle.eventSequences.RedactionReason
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScopeBuilder
import io.cratis.chronicle.eventStoreSubscriptions.IEventStoreSubscriptionsService
import io.cratis.chronicle.eventStoreSubscriptions.IEventStoreSubscriptionBuilder
import io.cratis.chronicle.externalServices.IExternalServicesService
import io.cratis.chronicle.secrets.ISecrets
import io.cratis.chronicle.secrets.SecretDescription
import io.cratis.chronicle.secrets.SecretStoreScope
import io.cratis.chronicle.externalServices.IExternalServiceBuilder
import io.cratis.chronicle.identities.IIdentityManagerService
import io.cratis.chronicle.jobs.IJobsService
import io.cratis.chronicle.namespaces.INamespacesService
import io.cratis.chronicle.observation.IReactorsService
import io.cratis.chronicle.observation.IReducersService
import io.cratis.chronicle.captures.Capture
import io.cratis.chronicle.captures.CaptureDeclarationResult
import io.cratis.chronicle.captures.CaptureValidationMessage
import io.cratis.chronicle.captures.CapturedEvent
import io.cratis.chronicle.captures.ICapturesService
import io.cratis.chronicle.eventSequences.EventSequenceId
import io.cratis.chronicle.observation.FailedPartition
import io.cratis.chronicle.observation.FastForwardResult
import io.cratis.chronicle.observation.IFailedPartitions
import io.cratis.chronicle.observation.IObservers
import io.cratis.chronicle.projections.IProjectionsService
import io.cratis.chronicle.projections.ProjectionQueryResult
import io.cratis.chronicle.readModels.IReadModelsService
import io.cratis.chronicle.readModels.ReadModelChangeset
import io.cratis.chronicle.readModels.ReadModelSnapshot
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.constraints.IConstraintsService
import io.cratis.chronicle.constraints.IUniqueConstraintBuilder
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.events.IEventTypesService
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.cratis.chronicle.seeding.IEventSeedingScopeBuilder
import io.cratis.chronicle.seeding.IEventSeedingService
import io.cratis.chronicle.transactions.UnitOfWork
import io.cratis.chronicle.webhooks.IWebhookDefinitionBuilder
import io.cratis.chronicle.webhooks.IWebhooksService
import java.util.concurrent.Flow as JdkFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.jdk9.flowPublish
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Java-friendly bridge for IEventLog operations.
 * Provides blocking versions of suspend functions for Java interop.
 */
object EventLogJavaBridge {
    @JvmStatic
    fun append(eventLog: IEventLog, eventSourceId: String, event: Any, options: AppendOptions?): AppendResult =
        runBlocking { eventLog.append(eventSourceId, event, options) }

    @JvmStatic
    fun appendMany(eventLog: IEventLog, eventSourceId: String, events: List<Any>, options: AppendOptions?): List<AppendResult> =
        runBlocking { eventLog.appendMany(eventSourceId, events, options) }

    @JvmStatic
    fun hasEventsFor(eventLog: IEventLog, eventSourceId: String): Boolean =
        runBlocking { eventLog.hasEventsFor(eventSourceId) }

    @JvmStatic
    fun getSequenceNumber(result: AppendResult): Long = result.sequenceNumber.value

    @JvmStatic
    fun getForEventSourceIdAndEventTypes(eventLog: IEventLog, eventSourceId: String, eventTypes: List<Class<*>>): List<AppendedEvent> =
        runBlocking { eventLog.getForEventSourceIdAndEventTypes(eventSourceId, eventTypes.map { it.kotlin }) }

    @JvmStatic
    fun getFromSequenceNumber(eventLog: IEventLog, sequenceNumber: Long, eventSourceId: String?, eventTypes: List<Class<*>>?): List<AppendedEvent> =
        runBlocking { eventLog.getFromSequenceNumber(EventSequenceNumber(sequenceNumber), eventSourceId, eventTypes?.map { it.kotlin }) }

    @JvmStatic
    fun getTailSequenceNumber(eventLog: IEventLog, eventSourceId: String?): Long =
        runBlocking { eventLog.getTailSequenceNumber(eventSourceId).value }

    @JvmStatic
    fun getNextSequenceNumber(eventLog: IEventLog): Long =
        runBlocking { eventLog.getNextSequenceNumber().value }

    /**
     * The tail sequence number as far as [observerType] is concerned - the position of the last
     * event of a type it actually handles, rather than of the sequence as a whole.
     */
    @JvmStatic
    fun getTailSequenceNumberForObserver(eventLog: IEventLog, observerType: Class<*>): Long =
        runBlocking { eventLog.getTailSequenceNumberForObserver(observerType.kotlin).value }

    /**
     * Completes a stream so no further events can be appended to it. Returns `true` when the
     * stream was completed, `false` when it was already completed or is the default stream (which
     * can never be completed).
     */
    @JvmStatic
    fun completeStream(eventLog: IEventLog, eventStreamType: String, eventStreamId: String): Boolean =
        runBlocking { eventLog.completeStream(eventStreamType, eventStreamId) is CompleteStreamResult.Success }

    /**
     * Permanently redacts a specific event instance, identified by its raw sequence number (as
     * returned by [AppendedEvent.getContext] via [io.cratis.chronicle.events.EventContext.getSequenceNumber]).
     *
     * This is a destructive content rewrite, not a field mask. A normal return means Chronicle accepted
     * the request; it erases the content afterwards, in the background.
     */
    @JvmStatic
    fun redact(eventLog: IEventLog, sequenceNumber: Long, reason: String) {
        runBlocking { eventLog.redact(EventSequenceNumber(sequenceNumber), RedactionReason(reason)) }
    }

    /** Permanently redacts all events for [eventSourceId], optionally narrowed to [eventTypes]. */
    @JvmStatic
    fun redactForEventSource(eventLog: IEventLog, eventSourceId: String, reason: String, eventTypes: List<Class<*>>) {
        runBlocking { eventLog.redactForEventSource(eventSourceId, RedactionReason(reason), eventTypes.map { it.kotlin }) }
    }

    /** Copies all events for [sourceId] onto [targetId] as a kernel job, optionally narrowed to [eventTypes]. Returns the job id. */
    @JvmStatic
    fun copyForEventSource(eventLog: IEventLog, sourceId: String, targetId: String, eventTypes: List<Class<*>>): String =
        runBlocking { eventLog.copyForEventSource(sourceId, targetId, eventTypes.map { it.kotlin }) }

    /**
     * Subscribes [callback] to [IEventLog.getAppendOperations], the hot flow that emits after every
     * completed append made through this instance. Java cannot collect a Kotlin `Flow` directly, so
     * this launches a background coroutine and hands each emission to [callback] as it arrives.
     * Returns the [Job] backing the subscription so it can be cancelled.
     */
    @JvmStatic
    fun watchAppendOperations(
        eventLog: IEventLog,
        callback: java.util.function.Consumer<List<io.cratis.chronicle.eventSequences.AppendedEventWithResult>>
    ): Job = CoroutineScope(Dispatchers.Default).launch {
        eventLog.appendOperations.collect { entries -> callback.accept(entries) }
    }
}

/**
 * Java-friendly bridge for [ConcurrencyScopeBuilder] operations.
 *
 * [ConcurrencyScopeBuilder.withSequenceNumber] takes an [io.cratis.chronicle.eventSequences.EventSequenceNumber],
 * a Kotlin value class Java cannot construct directly (its constructor is private on the JVM ABI).
 * This bridge wraps a raw `long` instead; every other builder method takes plain types and can be
 * called directly from Java on the returned builder.
 */
object ConcurrencyScopeBuilderJavaBridge {
    @JvmStatic
    fun withSequenceNumber(builder: ConcurrencyScopeBuilder, sequenceNumber: Long): ConcurrencyScopeBuilder =
        builder.withSequenceNumber(io.cratis.chronicle.eventSequences.EventSequenceNumber(sequenceNumber))
}

/**
 * Java-friendly bridge for ITransactionalEventSequence operations.
 */
object TransactionalEventSequenceJavaBridge {
    @JvmStatic
    fun append(sequence: ITransactionalEventSequence, eventSourceId: String, event: Any, options: AppendOptions?): AppendResult =
        runBlocking { sequence.append(eventSourceId, event, options) }

    @JvmStatic
    fun appendMany(sequence: ITransactionalEventSequence, eventSourceId: String, events: List<Any>, options: AppendOptions?): List<AppendResult> =
        runBlocking { sequence.appendMany(eventSourceId, events, options) }
}

/**
 * Java-friendly bridge for IReadModelsService operations.
 */
object ReadModelsJavaBridge {
    @JvmStatic
    fun register(service: IReadModelsService, vararg readModelClasses: Class<*>) {
        runBlocking {
            service.register(*readModelClasses.map { it.kotlin }.toTypedArray())
        }
    }

    @JvmStatic
    fun <T : Any> getInstanceByKey(service: IReadModelsService, readModelClass: Class<T>, key: String): T? =
        runBlocking { service.getInstanceByKey(readModelClass.kotlin, key) }

    @JvmStatic
    fun <T : Any> getInstances(service: IReadModelsService, readModelClass: Class<T>): List<T> =
        runBlocking { service.getInstances(readModelClass.kotlin) }

    /**
     * The same, capping the replay at [eventCount] events - faster, but able to return incomplete
     * state when the cap cuts off events that matter.
     */
    @JvmStatic
    fun <T : Any> getInstances(service: IReadModelsService, readModelClass: Class<T>, eventCount: Long): List<T> =
        runBlocking { service.getInstances(readModelClass.kotlin, eventCount) }

    @JvmStatic
    fun <T : Any> getSnapshotsById(service: IReadModelsService, readModelClass: Class<T>, key: String): List<ReadModelSnapshot<T>> =
        runBlocking { service.getSnapshotsById(readModelClass.kotlin, key) }

    /**
     * Subscribes [callback] to live changes for [readModelClass] via the typed
     * [IReadModelsService.watch] `Flow`, deserializing each changeset into [T]. Java cannot collect
     * a Kotlin `Flow` directly, so this launches a background coroutine and hands each changeset to
     * [callback] as it arrives. Returns the [Job] backing the subscription so it can be cancelled.
     */
    @JvmStatic
    fun <T : Any> watch(
        service: IReadModelsService,
        readModelClass: Class<T>,
        callback: java.util.function.Consumer<ReadModelChangeset<T>>
    ): Job = CoroutineScope(Dispatchers.Default).launch {
        service.watch(readModelClass.kotlin).collect { changeset -> callback.accept(changeset) }
    }

    /**
     * The same, handing a failed stream to [onError] rather than letting it go unhandled.
     *
     * A Kotlin caller wraps `collect` in its own `try`; Java has no equivalent reach into the
     * coroutine, so without this a watch that faults surfaces as an uncaught exception on a
     * background dispatcher and takes the subscription with it silently.
     */
    @JvmStatic
    fun <T : Any> watch(
        service: IReadModelsService,
        readModelClass: Class<T>,
        callback: java.util.function.Consumer<ReadModelChangeset<T>>,
        onError: java.util.function.Consumer<Throwable>
    ): Job = CoroutineScope(Dispatchers.Default).launch {
        try {
            service.watch(readModelClass.kotlin).collect { changeset -> callback.accept(changeset) }
        } catch (cause: Throwable) {
            if (cause is kotlinx.coroutines.CancellationException) throw cause
            onError.accept(cause)
        }
    }

    @JvmStatic
    fun dehydrateSession(service: IReadModelsService, readModelClass: Class<*>, key: String, sessionId: String) {
        runBlocking { service.dehydrateSession(readModelClass.kotlin, key, sessionId) }
    }

    @JvmStatic
    fun <T : Any> release(service: IReadModelsService, instance: T): T =
        runBlocking { service.release(instance) }

    @JvmStatic
    fun <T : Any> releaseMany(service: IReadModelsService, instances: List<T>): List<T> =
        runBlocking { service.releaseMany(instances) }

    @JvmStatic
    fun <T : Any> getMaterializedInstances(service: IReadModelsService, readModelClass: Class<T>, skip: Int, take: Int): List<T> =
        runBlocking { service.materialized.getInstances(readModelClass.kotlin, skip, take) }

    /**
     * Subscribes [callback] to the stored page of [readModelClass] through
     * [io.cratis.chronicle.readModels.IMaterializedReadModels.observeInstances], which emits the
     * whole page again every time it changes. Java cannot collect a Kotlin `Flow`, so this launches
     * a background coroutine and hands each page to [callback] as it arrives. Returns the [Job]
     * backing the subscription - cancel it to release the change stream.
     */
    @JvmStatic
    fun <T : Any> observeMaterializedInstances(
        service: IReadModelsService,
        readModelClass: Class<T>,
        skip: Int,
        take: Int,
        callback: java.util.function.Consumer<List<T>>
    ): Job = CoroutineScope(Dispatchers.Default).launch {
        service.materialized.observeInstances(readModelClass.kotlin, skip, take).collect { callback.accept(it) }
    }

    /** The same, handing a failed stream to [onError] - see [watch]. */
    @JvmStatic
    fun <T : Any> observeMaterializedInstances(
        service: IReadModelsService,
        readModelClass: Class<T>,
        skip: Int,
        take: Int,
        callback: java.util.function.Consumer<List<T>>,
        onError: java.util.function.Consumer<Throwable>
    ): Job = CoroutineScope(Dispatchers.Default).launch {
        try {
            service.materialized.observeInstances(readModelClass.kotlin, skip, take).collect { callback.accept(it) }
        } catch (cause: Throwable) {
            if (cause is kotlinx.coroutines.CancellationException) throw cause
            onError.accept(cause)
        }
    }

    /**
     * Returns a cold Java publisher of the stored page of [readModelClass]. Each subscriber starts
     * its own observation; pages are emitted only on demand. Cancelling a subscription releases its
     * observation, and failures are delivered to the subscriber's `onError`.
     *
     * @param service The read model service.
     * @param readModelClass The type of read model to observe.
     * @param skip Number of instances to skip.
     * @param take Maximum number of instances per page.
     * @return A publisher of page snapshots as the materialized state changes.
     */
    @JvmStatic
    fun <T : Any> observeMaterializedInstancesPublisher(
        service: IReadModelsService,
        readModelClass: Class<T>,
        skip: Int,
        take: Int
    ): JdkFlow.Publisher<List<T>> = flowPublish {
        service.materialized.observeInstances(readModelClass.kotlin, skip, take).collect { send(it) }
    }
}

/**
 * Java-friendly bridge for constraint builder operations.
 */
object ConstraintBuilderJavaBridge {
    @JvmStatic
    fun <TEvent : Any> uniqueFor(builder: IConstraintBuilder, eventClass: Class<TEvent>, message: String): IConstraintBuilder =
        builder.uniqueFor(eventClass.kotlin, message)
}

/**
 * Java-friendly bridge for unique constraint builder operations.
 *
 * Java has no equivalent of a Kotlin property reference (`SomeEvent::email`), so this bridge
 * takes the property name as a plain [String] and resolves it via [IUniqueConstraintBuilder.onWithPropertyName]
 * rather than [IUniqueConstraintBuilder.on].
 */
object UniqueConstraintBuilderJavaBridge {
    @JvmStatic
    fun <TEvent : Any> on(
        builder: IUniqueConstraintBuilder,
        eventClass: Class<TEvent>,
        propertyName: String
    ): IUniqueConstraintBuilder = builder.onWithPropertyName(eventClass.kotlin, propertyName)

    /**
     * Makes several properties of the event type unique together, by name.
     *
     * @param builder The unique constraint builder.
     * @param eventClass The event type the properties belong to.
     * @param propertyNames The property names that together must be unique.
     * @return The builder, for chaining.
     */
    @JvmStatic
    fun <TEvent : Any> on(
        builder: IUniqueConstraintBuilder,
        eventClass: Class<TEvent>,
        vararg propertyNames: String
    ): IUniqueConstraintBuilder = builder.onWithPropertyNames(eventClass.kotlin, *propertyNames)
}

/**
 * Java-friendly bridge for projection builder operations.
 */
object ProjectionBuilderJavaBridge {
    @JvmStatic
    fun <TReadModel : Any, TEvent : Any> from(
        builder: IProjectionBuilderFor<TReadModel>,
        eventClass: Class<TEvent>
    ): IProjectionBuilderFor<TReadModel> = builder.from(eventClass.kotlin)
}

/**
 * Java-friendly bridge for EventTypesService operations.
 */
object EventTypesServiceJavaBridge {
    @JvmStatic
    fun register(service: IEventTypesService, vararg eventClasses: Class<*>) {
        runBlocking {
            service.register(*eventClasses.map { it.kotlin }.toTypedArray())
        }
    }

    @JvmStatic
    fun registerSingle(service: IEventTypesService, eventClass: Class<*>) {
        runBlocking { service.registerSingle(eventClass.kotlin) }
    }

    @JvmStatic
    fun getAllGenerationsForEventType(service: IEventTypesService, eventTypeId: String): List<Eventtypes.EventTypeDetailsResponse> =
        runBlocking { service.getAllGenerationsForEventType(eventTypeId) }
}

/**
 * Java-friendly bridge for IConstraintsService operations.
 */
object ConstraintsServiceJavaBridge {
    @JvmStatic
    fun register(service: IConstraintsService, vararg constraints: Any) {
        runBlocking {
            service.register(*constraints)
        }
    }
}

/**
 * Java-friendly bridge for UnitOfWork operations.
 */
object UnitOfWorkJavaBridge {
    @JvmStatic
    fun commit(unitOfWork: UnitOfWork) {
        runBlocking { unitOfWork.commit() }
    }

    @JvmStatic
    fun rollback(unitOfWork: UnitOfWork) {
        runBlocking { unitOfWork.rollback() }
    }
}

/**
 * Java-friendly bridge for IEventStore artifact registration.
 */
object EventStoreJavaBridge {
    @JvmStatic
    fun registerAll(eventStore: IEventStore) {
        runBlocking { eventStore.registerAll() }
    }

    @JvmStatic
    fun awaitRegistration(eventStore: IEventStore) {
        runBlocking { eventStore.awaitRegistration() }
    }
}

/**
 * Java-friendly bridge for IReactorsService operations.
 */
object ReactorsServiceJavaBridge {
    @JvmStatic
    fun register(service: IReactorsService, reactor: Any): Job =
        runBlocking { service.register(reactor) }
}

/**
 * Java-friendly bridge for IReducersService operations.
 */
object ReducersServiceJavaBridge {
    @JvmStatic
    fun register(service: IReducersService, reducer: Any): Job =
        runBlocking { service.register(reducer) }
}

/**
 * Java-friendly bridge for IProjectionsService operations.
 */
object ProjectionsServiceJavaBridge {
    @JvmStatic
    fun register(service: IProjectionsService, vararg projections: Any) {
        runBlocking { service.register(*projections) }
    }

    /** Runs a projection declaration over the event log. */
    @JvmStatic
    fun query(service: IProjectionsService, declaration: String): ProjectionQueryResult =
        runBlocking { service.query(declaration) }

    /** Runs a projection declaration over a named event sequence. */
    @JvmStatic
    fun query(
        service: IProjectionsService,
        declaration: String,
        eventSequenceId: String
    ): ProjectionQueryResult =
        runBlocking { service.query(declaration, EventSequenceId(eventSequenceId)) }
}

/**
 * Java-friendly bridge for captures - sources outside Chronicle, pulled in and appended as events.
 */
object CapturesServiceJavaBridge {
    /** Every capture the event store holds, running or not. */
    @JvmStatic
    fun getAll(service: ICapturesService): List<Capture> = runBlocking { service.getAll() }

    /** Saves a declaration under an identifier, replacing whatever was held there. */
    @JvmStatic
    fun save(service: ICapturesService, id: String, declaration: String): CaptureDeclarationResult =
        runBlocking { service.save(id, declaration) }

    /** Checks a declaration without saving anything. */
    @JvmStatic
    fun validate(service: ICapturesService, declaration: String): List<CaptureValidationMessage> =
        runBlocking { service.validate(declaration) }

    /** Starts a capture, so it begins appending what its source produces. */
    @JvmStatic
    fun start(service: ICapturesService, id: String): List<CaptureValidationMessage> =
        runBlocking { service.start(id) }

    /** Stops a capture. It stays saved, and can be started again. */
    @JvmStatic
    fun stop(service: ICapturesService, id: String) {
        runBlocking { service.stop(id) }
    }

    /** Removes a capture entirely. Events it already appended stay exactly where they are. */
    @JvmStatic
    fun delete(service: ICapturesService, id: String) {
        runBlocking { service.delete(id) }
    }

    /** The events the named capture has appended, most recent first. Zero for [maxEvents] leaves it to the kernel. */
    @JvmStatic
    fun capturedEvents(service: ICapturesService, captureName: String, maxEvents: Int): List<CapturedEvent> =
        runBlocking { service.capturedEvents(captureName, maxEvents) }

    /** Makes the kernel hold a declaration under an identifier and, when [start] is set, run it. Safe to repeat. */
    @JvmStatic
    fun register(service: ICapturesService, id: String, declaration: String, start: Boolean): CaptureDeclarationResult =
        runBlocking { service.register(id, declaration, start) }
}

/**
 * Java-friendly bridge for the partitions observers are stuck on.
 */
object FailedPartitionsJavaBridge {
    /** The partitions the observer with this identifier is currently failing on. */
    @JvmStatic
    fun getFor(service: IFailedPartitions, observerId: String): List<FailedPartition> =
        runBlocking { service.getFor(observerId) }

    /** The partitions the observer declared by this class is currently failing on. */
    @JvmStatic
    fun getFor(service: IFailedPartitions, observerClass: Class<*>): List<FailedPartition> =
        runBlocking { service.getFor(observerClass.kotlin) }

    /** Asks the kernel to try a partition again, on the event log. */
    @JvmStatic
    fun retry(service: IFailedPartitions, observerId: String, partition: String) {
        runBlocking { service.retry(observerId, partition) }
    }

    /** Asks the kernel to try a partition again, on a named event sequence. */
    @JvmStatic
    fun retry(service: IFailedPartitions, observerId: String, partition: String, eventSequenceId: String) {
        runBlocking { service.retry(observerId, partition, EventSequenceId(eventSequenceId)) }
    }

    /** Asks the kernel to try a partition again for the observer declared by this class. */
    @JvmStatic
    fun retry(service: IFailedPartitions, observerClass: Class<*>, partition: String) {
        runBlocking { service.retry(observerClass.kotlin, partition) }
    }
}

/**
 * Java-friendly bridge for operational control of running observers.
 */
object ObserversJavaBridge {
    /** Fast forwards the observer with this identifier to the tail of the event log. */
    @JvmStatic
    fun fastForward(service: IObservers, observerId: String): FastForwardResult =
        runBlocking { service.fastForward(observerId) }

    /** Fast forwards the observer with this identifier to the tail of a named event sequence. */
    @JvmStatic
    fun fastForward(service: IObservers, observerId: String, eventSequenceId: String): FastForwardResult =
        runBlocking { service.fastForward(observerId, EventSequenceId(eventSequenceId)) }

    /** Fast forwards the observer declared by this class to the tail of its event sequence. */
    @JvmStatic
    fun fastForward(service: IObservers, observerClass: Class<*>): FastForwardResult =
        runBlocking { service.fastForward(observerClass.kotlin) }
}

/**
 * Java-friendly bridge for NamespacesService operations.
 */
object NamespacesServiceJavaBridge {
    @JvmStatic
    fun ensure(service: INamespacesService, namespaceName: String) {
        runBlocking { service.ensure(namespaceName) }
    }

    @JvmStatic
    fun getAll(service: INamespacesService): List<String> =
        runBlocking { service.getAll() }
}

/**
 * Java-friendly bridge for IIdentityManagerService operations.
 */
object IdentityManagerServiceJavaBridge {
    @JvmStatic
    fun rename(service: IIdentityManagerService, subject: String, name: String) {
        runBlocking { service.rename(subject, name) }
    }
}

/**
 * Java-friendly bridge for IEventSeedingService operations.
 */
object EventSeedingServiceJavaBridge {
    @JvmStatic
    fun seed(service: IEventSeedingService, vararg seeders: Any) {
        runBlocking { service.seed(*seeders) }
    }
}

/**
 * Java-friendly bridge for IEventSeedingBuilder operations.
 */
object EventSeedingBuilderJavaBridge {
    @JvmStatic
    fun <TEvent : Any> forEventType(
        builder: IEventSeedingBuilder,
        eventClass: Class<TEvent>,
        eventSourceId: String,
        events: List<TEvent>
    ): IEventSeedingBuilder = builder.forEventType(eventClass.kotlin, eventSourceId, events)
}

/**
 * Java-friendly bridge for IEventSeedingScopeBuilder operations.
 */
object EventSeedingScopeBuilderJavaBridge {
    @JvmStatic
    fun <TEvent : Any> forEventType(
        builder: IEventSeedingScopeBuilder,
        eventClass: Class<TEvent>,
        eventSourceId: String,
        events: List<TEvent>
    ): IEventSeedingScopeBuilder = builder.forEventType(eventClass.kotlin, eventSourceId, events)
}

/**
 * Java-friendly bridge for ExternalServicesService operations.
 */
object ExternalServicesServiceJavaBridge {
    @JvmStatic
    fun register(service: IExternalServicesService, name: String, configure: java.util.function.Consumer<IExternalServiceBuilder>) {
        runBlocking { service.register(name) { configure.accept(it) } }
    }
}

/**
 * Java-friendly bridge for the write-only secret store.
 */
object SecretsJavaBridge {
    @JvmStatic
    fun set(service: ISecrets, name: String, value: String, scope: SecretStoreScope) {
        runBlocking { service.set(name, value, scope) }
    }

    @JvmStatic
    fun remove(service: ISecrets, name: String, scope: SecretStoreScope): Boolean =
        runBlocking { service.remove(name, scope) }

    @JvmStatic
    fun list(service: ISecrets): List<SecretDescription> = runBlocking { service.list() }
}

/**
 * Java-friendly bridge for JobsService operations.
 */
object JobsServiceJavaBridge {
    @JvmStatic
    fun stop(service: IJobsService, jobId: String) {
        runBlocking { service.stop(jobId) }
    }

    @JvmStatic
    fun resume(service: IJobsService, jobId: String) {
        runBlocking { service.resume(jobId) }
    }

    @JvmStatic
    fun delete(service: IJobsService, jobId: String) {
        runBlocking { service.delete(jobId) }
    }

    @JvmStatic
    fun getJob(service: IJobsService, jobId: String): JobsOuterClass.JobSummaryResponse? =
        runBlocking { service.getJob(jobId) }

    @JvmStatic
    fun getJobs(service: IJobsService): List<JobsOuterClass.JobSummaryResponse> =
        runBlocking { service.getJobs() }

    @JvmStatic
    fun getJobSteps(service: IJobsService, jobId: String): List<JobsOuterClass.JobStepSummaryResponse> =
        runBlocking { service.getJobSteps(jobId) }
}

/**
 * Java-friendly bridge for event store subscription builder operations.
 */
object EventStoreSubscriptionBuilderJavaBridge {
    @JvmStatic
    fun <TEvent : Any> withEventType(builder: IEventStoreSubscriptionBuilder, eventClass: Class<TEvent>): IEventStoreSubscriptionBuilder =
        builder.withEventType(eventClass.kotlin)
}

/**
 * Java-friendly bridge for EventStoreSubscriptionsService operations.
 */
object EventStoreSubscriptionsServiceJavaBridge {
    @JvmStatic
    fun subscribe(
        service: IEventStoreSubscriptionsService,
        id: String,
        sourceEventStore: String,
        configure: java.util.function.Consumer<IEventStoreSubscriptionBuilder>
    ) {
        runBlocking { service.subscribe(id, sourceEventStore) { configure.accept(it) } }
    }

    @JvmStatic
    fun unsubscribe(service: IEventStoreSubscriptionsService, id: String) {
        runBlocking { service.unsubscribe(id) }
    }

    @JvmStatic
    fun getAll(service: IEventStoreSubscriptionsService): List<ObservationEventstoresubscriptions.EventStoreSubscriptionDefinition> =
        runBlocking { service.getAll() }
}

/**
 * Java-friendly bridge for webhook definition builder operations.
 */
object WebhookDefinitionBuilderJavaBridge {
    @JvmStatic
    fun <TEvent : Any> withEventType(builder: IWebhookDefinitionBuilder, eventClass: Class<TEvent>): IWebhookDefinitionBuilder =
        builder.withEventType(eventClass.kotlin)
}

/**
 * Java-friendly bridge for WebhooksService operations.
 */
object WebhooksServiceJavaBridge {
    @JvmStatic
    fun register(service: IWebhooksService, vararg definers: Any) {
        runBlocking { service.register(*definers) }
    }

    @JvmStatic
    fun register(service: IWebhooksService, id: String, targetUrl: String, configure: java.util.function.Consumer<IWebhookDefinitionBuilder>) {
        runBlocking { service.register(id, targetUrl) { configure.accept(it) } }
    }

    @JvmStatic
    fun getAll(service: IWebhooksService): List<ObservationWebhooks.WebhookDefinition> =
        runBlocking { service.getAll() }

    @JvmStatic
    fun remove(service: IWebhooksService, id: String) {
        runBlocking { service.remove(id) }
    }
}

/**
 * Java-friendly bridge for CausationManager operations.
 */
object CausationManagerJavaBridge {
    @JvmStatic
    fun add(manager: CausationManager, typeName: String, properties: Map<String, String>) {
        manager.add(CausationType(typeName), properties)
    }
}

/**
 * Java-friendly bridge for ComplianceService operations.
 */
object ComplianceServiceJavaBridge {
    @JvmStatic
    fun release(service: IComplianceService, subject: String, schema: String, payload: String): String =
        runBlocking { service.release(subject, schema, payload) }

    @JvmStatic
    fun deleteEncryptionKey(service: IComplianceService, identifier: String) {
        runBlocking { service.deleteEncryptionKey(identifier) }
    }
}
