// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.readModels

import Cratis.Chronicle.Contracts.Compliance.ComplianceGrpcKt
import Cratis.Chronicle.Contracts.ReadModelExplorer.ReadModelExplorerGrpcKt
import Cratis.Chronicle.Contracts.ReadModelExplorer.Readmodelexplorer
import Cratis.Chronicle.Contracts.ReadModels.MaterializedReadModelsGrpcKt
import Cratis.Chronicle.Contracts.ReadModels.ReadModelsGrpcKt
import Cratis.Chronicle.Contracts.ReadModels.Readmodels
import bcl.Bcl
import io.cratis.chronicle.Subject
import io.cratis.chronicle.compliance.ComplianceService
import io.cratis.chronicle.refuseUnsuccessful
import io.cratis.fundamentals.concepts.ConceptAs
import io.cratis.chronicle.eventSequences.AppendedEvent
import io.cratis.chronicle.eventSequences.EventSequenceId
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.IEventSequence
import io.cratis.chronicle.json.chronicleGson
import io.cratis.chronicle.observation.BatchContext
import io.cratis.chronicle.observation.ReduceResult
import io.cratis.chronicle.observation.ReducerFold
import io.cratis.chronicle.observation.ReducerRegistration
import io.cratis.chronicle.observation.unwrapReflectionFailure
import io.cratis.chronicle.schemas.JsonSchemaGenerator
import io.cratis.chronicle.schemas.rejectReadModelPropertyDefaults
import io.cratis.chronicle.sinks.ExternalServiceReplay
import io.cratis.chronicle.sinks.ExternalServiceSink
import io.cratis.chronicle.sinks.WellKnownSinkTypes
import io.cratis.chronicle.toUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.hasAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible

/** Resolves the read model identifier for [this] class: the [ReadModel.id] override, or the class simple name. */
internal fun KClass<*>.readModelIdentifier(): String {
    val ann = findAnnotation<ReadModel>()
    return ann?.id?.ifEmpty { simpleName!! } ?: simpleName!!
}

/**
 * Registers read models with the kernel and reads them back.
 *
 * @param readModelNamingPolicy Names the container each read model is stored in. Only the container
 *   name comes from it; the read model identifier is unaffected.
 */
class ReadModelsService(
    private val eventStoreName: String,
    private val namespace: String,
    private val stub: ReadModelsGrpcKt.ReadModelsCoroutineStub,
    materializedStub: MaterializedReadModelsGrpcKt.MaterializedReadModelsCoroutineStub,
    private val readModelExplorerStub: ReadModelExplorerGrpcKt.ReadModelExplorerCoroutineStub,
    complianceStub: ComplianceGrpcKt.ComplianceCoroutineStub,
    private val defaultSinkTypeId: String,
    private val readModelNamingPolicy: ReadModelNamingPolicy
) : IReadModelsService {
    /** Creates a service that names containers after the read model identifier. */
    constructor(
        eventStoreName: String,
        namespace: String,
        stub: ReadModelsGrpcKt.ReadModelsCoroutineStub,
        materializedStub: MaterializedReadModelsGrpcKt.MaterializedReadModelsCoroutineStub,
        readModelExplorerStub: ReadModelExplorerGrpcKt.ReadModelExplorerCoroutineStub,
        complianceStub: ComplianceGrpcKt.ComplianceCoroutineStub,
        defaultSinkTypeId: String = WellKnownSinkTypes.MONGODB
    ) : this(
        eventStoreName,
        namespace,
        stub,
        materializedStub,
        readModelExplorerStub,
        complianceStub,
        defaultSinkTypeId,
        DefaultReadModelNamingPolicy
    )

    private sealed interface RegisteredReducer {
        data class Active(val eventSequenceId: String) : RegisteredReducer
        data class Passive(val instance: Any, val registration: ReducerRegistration) : RegisteredReducer
    }

    private val compliance = ComplianceService(eventStoreName, namespace, complianceStub)
    internal lateinit var resolveEventSequence: (EventSequenceId) -> IEventSequence
    private val registeredReducers = ConcurrentHashMap<KClass<*>, RegisteredReducer>()

    internal fun registerReducer(reducer: Any, registration: ReducerRegistration) {
        registration.readModelClass?.let { readModelClass ->
            registeredReducers[readModelClass] = if (registration.isActive) {
                RegisteredReducer.Active(registration.eventSequenceId)
            } else {
                RegisteredReducer.Passive(reducer, registration)
            }
        }
    }

    override val materialized: IMaterializedReadModels = MaterializedReadModels(eventStoreName, namespace, materializedStub)

    override suspend fun register(vararg readModelClasses: KClass<*>) {
        for (cls in readModelClasses) {
            registerWithObserver(cls, 0, "")
        }
    }

    /**
     * Registers a read model and associates it with the given observer type and identifier.
     * Called internally by [io.cratis.chronicle.observation.ReducersService] and
     * [io.cratis.chronicle.projections.ProjectionsService] so that observer info is derived
     * from the reducer/projection rather than from the [ReadModel] annotation.
     *
     * @param cls Read model class to register.
     * @param observerType 0 = NotSet, 1 = Reducer, 2 = Projection.
     * @param observerIdentifier Simple name of the reducer or projection that produces this model.
     * @param passive Whether the observer that produces this model is passive. A passive reducer has no
     *   observer writing it to a sink, so it registers with no sink and is reduced locally on read.
     *   A model annotated [Passive] is always registered that way.
     */
    internal suspend fun registerWithObserver(
        cls: KClass<*>,
        observerType: Int,
        observerIdentifier: String,
        passive: Boolean = false
    ) {
        rejectReadModelPropertyDefaults(cls)
        val ann = cls.findAnnotation<ReadModel>()
        val identifier = cls.readModelIdentifier()
        val displayName = ann?.displayName?.ifEmpty { cls.simpleName!! } ?: cls.simpleName!!

        val definition = Readmodels.ReadModelDefinition.newBuilder()
            .setType(
                Readmodels.ReadModelType.newBuilder()
                    .setIdentifier(identifier)
                    .build()
            )
            .setContainerName(readModelNamingPolicy.getReadModelName(cls.java))
            .setDisplayName(displayName)
            .setSink(sinkFor(cls, passive))
            .setSchema(JsonSchemaGenerator.generate(cls))
            .setObserverTypeValue(observerType)
            .setObserverIdentifier(observerIdentifier)
            .build()

        registerDefinitions(listOf(definition))
    }

    /**
     * The sink a read model registers with: none for a passive one, the external service it declares with
     * [ExternalServiceSink], otherwise the configured default.
     */
    private fun sinkFor(cls: KClass<*>, passive: Boolean): Readmodels.SinkDefinition {
        val sink = Readmodels.SinkDefinition.newBuilder()
            // lo=1 ensures the field serializes on the wire so C# protobuf-net
            // sees a non-null Guid (Guid.Empty maps to 00000001-... on server side,
            // which is used only as a configuration reference key).
            .setConfigurationId(Bcl.Guid.newBuilder().setLo(1L).setHi(0L).build())

        if (passive || cls.findAnnotation<Passive>() != null) {
            return sink.setTypeId(WellKnownSinkTypes.NONE).build()
        }

        val externalService = cls.findAnnotation<ExternalServiceSink>()
            ?: return sink.setTypeId(defaultSinkTypeId).build()

        val names = mutableSetOf(externalService.service.trim())
        val then = externalService.then.map { target ->
            require(target.service.isNotBlank()) { "A further service of @ExternalServiceSink on '${cls.simpleName}' must be named" }
            require(target.upsert.isNotBlank()) { "The further service '${target.service}' of @ExternalServiceSink on '${cls.simpleName}' must name an upsert operation" }
            require(target.read.isNotBlank()) { "The further service '${target.service}' of @ExternalServiceSink on '${cls.simpleName}' must name a read operation" }
            require(names.add(target.service.trim())) { "@ExternalServiceSink on '${cls.simpleName}' names the service '${target.service}' more than once" }
            Readmodels.ExternalServiceSinkTarget.newBuilder()
                .setService(target.service)
                .setUpsert(target.upsert)
                .setRemove(target.remove)
                .setRead(target.read)
                .build()
        }

        return sink
            .setTypeId(WellKnownSinkTypes.EXTERNAL_SERVICE)
            .setExternalService(
                Readmodels.ExternalServiceSinkConfiguration.newBuilder()
                    .addAllThen(then)
                    .setService(externalService.service)
                    .setUpsert(externalService.upsert)
                    .setRemove(externalService.remove)
                    .setRead(externalService.read)
                    .setReplay(
                        when (externalService.replay) {
                            ExternalServiceReplay.Allowed -> Readmodels.ExternalServiceReplay.Allowed
                            ExternalServiceReplay.Disallowed -> Readmodels.ExternalServiceReplay.Disallowed
                            ExternalServiceReplay.Derived -> Readmodels.ExternalServiceReplay.Derived
                        }
                    )
                    .build()
            )
            .build()
    }

    /**
     * Registers read model definitions that are already built - the definitions of property graphs, which
     * are not described by a read model class.
     *
     * @param definitions The definitions to register.
     */
    internal suspend fun registerDefinitions(definitions: List<Readmodels.ReadModelDefinition>) {
        if (definitions.isEmpty()) return

        val request = Readmodels.RegisterManyRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setOwnerValue(1) // CLIENT
            .addAllReadModels(definitions)
            .setSourceValue(1)
            .build()

        stub.registerMany(request)
    }

    override suspend fun <T : Any> getInstanceByKey(readModelClass: KClass<T>, key: String): T? {
        (registeredReducers[readModelClass] as? RegisteredReducer.Passive)?.let { (reducer, registration) ->
            val events = sequenceFor(registration).getForEventSourceIdAndEventTypes(key, registration.eventClasses())
                .filter { registration.accepts(it) }
            if (events.isEmpty()) return null
            return fold(events, reducer, registration)?.let { release(readModelClass.java.cast(it)) }
        }

        val request = Readmodels.GetInstanceByKeyRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setReadModelIdentifier(readModelClass.readModelIdentifier())
            .setEventSequenceId(EventSequenceId.eventLog.value)
            .setReadModelKey(key)
            .setSessionId("")
            .build()

        val response = stub.getInstanceByKeyWithRetry(request)
        return if (response.readModel.isNullOrBlank() || response.readModel == "null") {
            null
        } else {
            chronicleGson.fromJson(response.readModel, readModelClass.java)
        }
    }

    override suspend fun <T : Any> getInstances(readModelClass: KClass<T>, eventCount: Long?): List<T> {
        val registeredReducer = registeredReducers[readModelClass]
        if (registeredReducer is RegisteredReducer.Passive) {
            val (reducer, registration) = registeredReducer
            val events = sequenceFor(registration).getFromSequenceNumber(EventSequenceNumber.first, eventTypes = registration.eventClasses())
                .filter { registration.accepts(it) }
                .sortedBy { it.context.sequenceNumber }
            val bounded = if (eventCount == null) events else events.take(eventCount.coerceIn(0L, events.size.toLong()).toInt())
            return releaseMany(bounded.groupBy { it.context.eventSourceId }.values.mapNotNull { sourceEvents ->
                fold(sourceEvents, reducer, registration)?.let { readModelClass.java.cast(it) }
            })
        }

        // Bounded reads replay through the connected reducer on its registered sequence.
        val eventSequenceId = if (eventCount != null && registeredReducer is RegisteredReducer.Active) {
            registeredReducer.eventSequenceId
        } else {
            EventSequenceId.eventLog.value
        }
        val builder = Readmodels.GetAllInstancesRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setReadModelIdentifier(readModelClass.readModelIdentifier())
            .setEventSequenceId(eventSequenceId)
        if (eventCount != null) builder.setEventCount(eventCount)

        val request = builder.build()
        return retryUnavailableRead(stub) { stub.getAllInstances(request) }.instancesList
            .map { chronicleGson.fromJson(it, readModelClass.java) }
    }

    private fun sequenceFor(registration: ReducerRegistration): IEventSequence =
        resolveEventSequence(EventSequenceId(registration.eventSequenceId))

    private fun ReducerRegistration.accepts(event: AppendedEvent): Boolean =
        (filters.eventSourceType.isEmpty() || event.context.eventSourceType == filters.eventSourceType) &&
            (filters.eventStreamType == "All" || event.context.eventStreamType == filters.eventStreamType) &&
            event.context.tags.containsAll(filters.filterTags)

    private fun ReducerRegistration.eventClasses(): List<KClass<*>> = eventTypes.values.distinct()

    /**
     * Folds a passive reducer locally, through its per-event handlers or its batch method alike. There
     * is no kernel to recover a failed fold here, so a failure - or a deferral, which has nowhere to go
     * - is thrown to the caller reading the read model.
     */
    private suspend fun fold(events: List<AppendedEvent>, reducer: Any, registration: ReducerRegistration): Any? {
        val context = BatchContext.unknown(registration.id, registration.eventSequenceId)
        return when (val result = ReducerFold(registration, reducer).reduce(events.sortedBy { it.context.sequenceNumber }, null, context)) {
            is ReduceResult.Reduced -> result.state
            is ReduceResult.Failed -> throw result.error.unwrapReflectionFailure()
            is ReduceResult.Deferred -> throw IllegalStateException("A passive reducer cannot defer, as it is folded on read.")
        }
    }

    override suspend fun <T : Any> getSnapshotsById(readModelClass: KClass<T>, key: String): List<ReadModelSnapshot<T>> {
        val request = Readmodelexplorer.AllSnapshotsForReadModelRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setReadModel(readModelClass.readModelIdentifier())
            .setEventSequenceId(EventSequenceId.eventLog.value)
            .setReadModelKey(key)
            .setGrouping("")
            .build()

        val result = readModelExplorerStub.allSnapshotsForReadModel(request)
        refuseUnsuccessful(
            "get snapshots",
            result.isAuthorized,
            "",
            result.exceptionMessagesList,
            result.validationResultsList.map { it.message }
        )
        return result.dataList.map { it.toTyped(readModelClass) }
    }

    override fun <T : Any> watch(readModelClass: KClass<T>): Flow<ReadModelChangeset<T>> {
        val request = Readmodels.WatchRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setReadModelIdentifier(readModelClass.readModelIdentifier())
            .setEventSequenceId(EventSequenceId.eventLog.value)
            .build()

        return stub.watch(request).map { it.toTyped(readModelClass) }
    }

    override suspend fun dehydrateSession(readModelClass: KClass<*>, key: String, sessionId: String) {
        val request = Readmodels.DehydrateSessionRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setReadModelIdentifier(readModelClass.readModelIdentifier())
            .setEventSequenceId(EventSequenceId.eventLog.value)
            .setReadModelKey(key)
            .setSessionId(sessionId)
            .build()

        stub.dehydrateSession(request)
    }

    override suspend fun <T : Any> release(instance: T, subject: String?): T {
        val resolvedSubject = subject ?: resolveSubject(instance) ?: return instance
        val schema = JsonSchemaGenerator.generate(instance::class)
        val payload = chronicleGson.toJson(instance)
        val released = compliance.release(resolvedSubject, schema, payload)
        @Suppress("UNCHECKED_CAST")
        return chronicleGson.fromJson(released, instance::class.java) as T
    }

    override suspend fun <T : Any> releaseMany(instances: List<T>): List<T> = instances.map { release(it) }

    /**
     * Resolves the compliance subject for [instance].
     *
     * Resolution order: a property annotated [io.cratis.chronicle.Subject] that carries a value,
     * falling back to a property named `id` (case-insensitive) - the convention every read model
     * followed before [io.cratis.chronicle.Subject] existed, kept so nothing that already relies on
     * it breaks.
     */
    private fun resolveSubject(instance: Any): String? {
        val properties = instance::class.memberProperties
        val explicit = properties
            .firstOrNull { it.hasAnnotation<Subject>() }
            ?.let { subjectValueOf(readProperty(it, instance)) }

        return explicit ?: properties
            .firstOrNull { it.name.equals("id", ignoreCase = true) }
            ?.let { subjectValueOf(readProperty(it, instance)) }
    }

    /**
     * Reads [property] off [instance], forcing accessibility first.
     *
     * A Kotlin data class exposes a public getter, so this changes nothing for one. A Java `record`
     * component has no such getter by Kotlin's reckoning - reflection falls back to the backing
     * field directly, which a record always declares `private final` - so without this the call
     * throws [IllegalAccessException] for every Java-authored read model.
     */
    private fun readProperty(property: KProperty1<out Any, *>, instance: Any): Any? {
        property.isAccessible = true
        return property.call(instance)
    }

    /** Unwraps a resolved subject property's value to the string a release call needs. */
    private fun subjectValueOf(value: Any?): String? = when (value) {
        null -> null
        is ConceptAs<*> -> subjectValueOf(value.value())
        is String -> value.ifEmpty { null }
        else -> value.toString().ifEmpty { null }
    }

    private fun <T : Any> Readmodelexplorer.ReadModelSnapshotResponse.toTyped(readModelClass: KClass<T>): ReadModelSnapshot<T> =
        ReadModelSnapshot(
            instance = chronicleGson.fromJson(instance, readModelClass.java),
            events = eventsList,
            occurred = if (hasOccurred()) occurred.value.toInstantOrNull() else null,
            correlationId = if (hasCorrelationId()) correlationId.toUuid() else null
        )

    private fun <T : Any> Readmodels.ReadModelChangeset.toTyped(readModelClass: KClass<T>): ReadModelChangeset<T> =
        ReadModelChangeset(
            namespace = namespace,
            modelKey = modelKey,
            readModel = if (removed || readModel.isNullOrBlank() || readModel == "null") {
                null
            } else {
                chronicleGson.fromJson(readModel, readModelClass.java)
            },
            removed = removed,
            changeType = changeType.toClient(),
            eventSequenceNumber = eventSequenceNumber,
            occurred = if (hasOccurred()) occurred.value.toInstantOrNull() else null,
            correlationId = if (hasCorrelationId()) correlationId.toUuid() else null
        )
}

private fun String.toInstantOrNull(): Instant? = try {
    Instant.parse(this)
} catch (e: Exception) {
    null
}

private fun Readmodels.ReadModelChangeType.toClient(): ReadModelChangeType = when (this) {
    Readmodels.ReadModelChangeType.Added -> ReadModelChangeType.Added
    Readmodels.ReadModelChangeType.Removed -> ReadModelChangeType.Removed
    else -> ReadModelChangeType.Modified
}
