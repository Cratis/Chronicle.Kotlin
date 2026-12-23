// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder
import io.cratis.chronicle.events.migrations.IEventTypeMigration
import io.cratis.chronicle.schemas.EventPropertyDefaults
import io.cratis.chronicle.schemas.JsonSchemaGenerator
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass
import kotlin.reflect.full.createInstance
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.isSubclassOf

class EventTypesService internal constructor(
    private val eventStoreName: String,
    private val stub: EventTypesGrpcKt.EventTypesCoroutineStub,
    private val kernelVersion: () -> String?
) : IEventTypesService {
    constructor(eventStoreName: String, stub: EventTypesGrpcKt.EventTypesCoroutineStub) : this(eventStoreName, stub, { null })

    private val registeredEventTypes: MutableSet<EventTypeDescriptor> = ConcurrentHashMap.newKeySet()

    /**
     * Register one or more event types with the event store. [eventClasses] may contain plain
     * `@EventType`-annotated classes and/or [IEventTypeMigration] classes describing how to
     * migrate between two generations of the same event type — both are discovered by reflection
     * and merged into a single registration per event type id.
     */
    override suspend fun register(vararg eventClasses: KClass<*>) {
        recordEventTypeDescriptors(eventClasses.toList())
        val registrations = buildRegistrations(eventClasses.toList())
        if (registrations.isEmpty()) return
        val request = Eventtypes.RegisterEventTypesRequest.newBuilder()
            .setEventStore(eventStoreName)
            .addAllTypes(registrations)
            .setDisableValidation(false)
            .build()
        stub.registerEventTypes(request).ensureSuccess("register event types")
    }

    /** Register a single event type with the event store. */
    override suspend fun registerSingle(eventClass: KClass<*>) {
        recordEventTypeDescriptors(listOf(eventClass))
        val registration = buildRegistrations(listOf(eventClass)).firstOrNull() ?: return
        val request = Eventtypes.RegisterSingleEventTypeRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setType(registration)
            .build()
        stub.registerSingleEventType(request).ensureSuccess("register event type")
    }

    /** Get all known generations, and their migrations, for the given [eventTypeId]. */
    override suspend fun getAllGenerationsForEventType(eventTypeId: String): List<Eventtypes.EventTypeDetailsResponse> {
        val request = Eventtypes.AllEventTypeGenerationsRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setEventTypeId(eventTypeId)
            .build()
        return stub.allEventTypeGenerations(request).dataList
    }

    override fun getRegisteredEventTypes(): List<EventTypeDescriptor> = registeredEventTypes.toList()

    /** Records the [EventTypeDescriptor] for every `@EventType`-annotated class among [classes]. */
    private fun recordEventTypeDescriptors(classes: List<KClass<*>>) {
        classes.forEach { cls ->
            val ann = cls.findAnnotation<EventType>() ?: return@forEach
            val id = ann.id.ifEmpty { cls.simpleName!! }
            registeredEventTypes.add(EventTypeDescriptor(EventTypeId(id), EventTypeGeneration(ann.generation), ann.tombstone))
        }
    }

    private fun buildRegistrations(classes: List<KClass<*>>): List<Eventtypes.EventTypeRegistration> {
        // Without a readable version, register without markers: they are optional, the registration is not.
        val markNullable = supportsNullableMarkers(runCatching { kernelVersion() }.getOrNull())
        val eventEntries = classes.mapNotNull { cls -> cls.findAnnotation<EventType>()?.let { it to cls } }
        val eventsById = eventEntries.groupBy { (ann, cls) -> ann.id.ifEmpty { cls.simpleName!! } }

        val migrations = classes
            .filter { it.isSubclassOf(IEventTypeMigration::class) }
            .map { it.instantiateMigration() }
        val migrationsById = migrations.groupBy { it.targetEventTypeId() }

        val ids = (eventsById.keys + migrationsById.keys).distinct()
        return ids.map { id -> buildRegistration(id, eventsById[id].orEmpty(), migrationsById[id].orEmpty(), markNullable) }
    }

    private fun buildRegistration(
        id: String,
        eventEntries: List<Pair<EventType, KClass<*>>>,
        migrations: List<IEventTypeMigration<Any, Any>>,
        markNullable: Boolean
    ): Eventtypes.EventTypeRegistration {
        val latest = eventEntries.maxByOrNull { (ann, _) -> ann.generation }
        val generation = latest?.first?.generation ?: migrations.maxOf { it.targetGeneration() }
        val tombstone = latest?.first?.tombstone ?: false
        val latestClass = latest?.second ?: migrations.maxByOrNull { it.targetGeneration() }?.targetClass
        val schema = latestClass?.let { JsonSchemaGenerator.generateEventType(it, markNullable = markNullable) } ?: "{}"

        val builder = Eventtypes.EventTypeRegistration.newBuilder()
            .setSchema(schema)
            .setType(
                Eventtypes.EventType.newBuilder()
                    .setId(id)
                    .setGeneration(generation)
                    .setTombstone(tombstone)
                    .build()
            )

        val addedGenerations = mutableSetOf<Int>()
        eventEntries.forEach { (ann, cls) -> builder.addGenerationIfAbsent(addedGenerations, id, ann.generation, cls, markNullable) }

        migrations.forEach { migration ->
            val fromGeneration = migration.sourceGeneration()
            val toGeneration = migration.targetGeneration()
            check(toGeneration == fromGeneration + 1) {
                "Migration from generation $fromGeneration to $toGeneration for event type '$id' is invalid. " +
                    "The target generation must be exactly one more than the source generation."
            }

            val upcastBuilder = EventTypeMigrationBuilder<Any, Any>()
            migration.upcast(upcastBuilder)
            val downcastBuilder = EventTypeMigrationBuilder<Any, Any>()
            migration.downcast(downcastBuilder)

            builder.addMigrations(
                Eventtypes.EventTypeMigrationDefinition.newBuilder()
                    .setFromGeneration(fromGeneration)
                    .setToGeneration(toGeneration)
                    .setUpcastJmesPath(upcastBuilder.toJson())
                    .setDowncastJmesPath(downcastBuilder.toJson())
                    .build()
            )

            builder.addGenerationIfAbsent(addedGenerations, id, fromGeneration, migration.sourceClass, markNullable)
            builder.addGenerationIfAbsent(addedGenerations, id, toGeneration, migration.targetClass, markNullable)
        }

        return builder.build()
    }

    private fun Eventtypes.EventTypeRegistration.Builder.addGenerationIfAbsent(
        added: MutableSet<Int>,
        id: String,
        generation: Int,
        cls: KClass<*>?,
        markNullable: Boolean
    ) {
        if (added.add(generation)) {
            val defaults = EventPropertyDefaults(id)
            val schema = cls?.let { JsonSchemaGenerator.generateEventType(it, defaults, markNullable) } ?: "{}"
            addGenerations(
                Eventtypes.EventTypeGenerationDefinition.newBuilder()
                    .setGeneration(generation)
                    .setSchema(schema)
                    .putAllPropertyDefaults(defaults.values)
                    .build()
            )
        }
    }
}

// Accept a release version (optionally with build metadata), but no prerelease suffix.
private val releaseVersion = Regex("""(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:\+[0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*)?""")

private fun supportsNullableMarkers(version: String?): Boolean {
    val (majorText, minorText, patchText) = version?.let(releaseVersion::matchEntire)?.destructured ?: return false
    val major = majorText.toIntOrNull() ?: return false
    val minor = minorText.toIntOrNull() ?: return false
    val patch = patchText.toIntOrNull() ?: return false
    return when {
        major != 19 -> major > 19
        minor != 226 -> minor > 226
        else -> patch >= 1
    }
}

// A successful envelope carries no diagnostic worth reporting - the wire type only marks the
// diagnostic fields as present because protobuf makes every singular/repeated field technically
// optional. Registration silently dropping an event type is otherwise indistinguishable from a
// successful no-op registration, so every registration call must be checked (#86).
private fun ensureSuccessMessage(operation: String, isAuthorized: Boolean, authorizationFailureReason: String, exceptionMessages: List<String>) {
    if (!isAuthorized) throw ChronicleCommandRejected(operation, authorizationFailureReason.ifEmpty { "not authorized" })
    if (exceptionMessages.isNotEmpty()) throw ChronicleCommandRejected(operation, exceptionMessages.joinToString("; "))
}

private fun Eventtypes.CommandResult.ensureSuccess(operation: String) =
    ensureSuccessMessage(operation, isAuthorized, authorizationFailureReason, exceptionMessagesList)

@Suppress("UNCHECKED_CAST")
private fun KClass<*>.instantiateMigration(): IEventTypeMigration<Any, Any> =
    (objectInstance ?: createInstance()) as IEventTypeMigration<Any, Any>

private fun IEventTypeMigration<Any, Any>.targetEventTypeId(): String {
    val ann = targetClass.findAnnotation<EventType>()
        ?: error("Migration target class '${targetClass.simpleName}' must be annotated with @EventType.")
    return ann.id.ifEmpty { targetClass.simpleName!! }
}

private fun IEventTypeMigration<Any, Any>.targetGeneration(): Int =
    (
        targetClass.findAnnotation<EventType>()
            ?: error("Migration target class '${targetClass.simpleName}' must be annotated with @EventType.")
        ).generation

private fun IEventTypeMigration<Any, Any>.sourceGeneration(): Int =
    (
        sourceClass.findAnnotation<EventType>()
            ?: error("Migration source class '${sourceClass.simpleName}' must be annotated with @EventType.")
        ).generation
