// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.artifacts

import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSources
import io.cratis.chronicle.captures.ICapture
import io.cratis.chronicle.warnIfRefused
import io.cratis.chronicle.warnRefused
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.cratis.chronicle.eventSources.IEventSources
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.reflect.KClass
import kotlin.reflect.full.hasAnnotation
import kotlin.reflect.full.memberFunctions

/**
 * Registers every artifact an application owns with the kernel, in the order the kernel needs them.
 *
 * Order is not cosmetic. Event types come first because everything else refers to them; read models
 * follow so observers have somewhere to write; observers are registered before seeding so that seeded
 * events are never appended to a store nobody is watching yet.
 *
 * Calling [registerAll] more than once is safe and expected — the client calls it again on every
 * reconnect, since a kernel that restarted has forgotten the declarations made to it. Reactors and
 * reducers that started successfully already re-establish their own observations; those that failed
 * are retried on the next pass. An observer failure does not block the remaining observers, captures,
 * or seeding. After the remaining work completes, [registerAll] throws [ArtifactRegistrationFailed]
 * naming every observer that failed. The initial gate still completes, so appends never wait
 * indefinitely on a broken artifact; failed observers are retried on the next pass.
 *
 * @param eventStore The event store to register into.
 * @param artifacts The artifacts to register.
 * @param activator Creates the instances for artifacts registered as objects rather than as classes.
 */
class ArtifactRegistrations(
    private val eventStore: IEventStore,
    private val artifacts: IClientArtifacts,
    private val activator: IArtifactActivator = ArtifactActivator
) {
    private val mutex = Mutex()
    private val initial = CompletableDeferred<Unit>()
    private val startedReactors = mutableSetOf<KClass<*>>()
    private val startedReducers = mutableSetOf<KClass<*>>()

    /**
     * Which discovered reactors the event store runs. In a branch only the reactors that opted in for the branch name
     * run; everywhere else every reactor does. Set before the first registration pass.
     */
    internal var admitsReactor: (KClass<*>) -> Boolean = { true }

    /** Completes once the first full registration pass has finished. */
    val completed: Deferred<Unit> get() = initial

    internal fun completeInitialAttempt() {
        initial.complete(Unit)
    }

    /** Registers everything with the kernel. */
    suspend fun registerAll() = mutex.withLock {
        try {
            register()
        } finally {
            // Even a pass that threw counts as attempted. Anything waiting on the first one - the
            // first append, awaitRegistration() - has to be let through either way, without waiting
            // for a later retry or reconnect.
            completeInitialAttempt()
        }
    }

    private suspend fun register() {
        // Event types have to exist before anything that refers to them - observers, constraints and
        // projections are all expressed in terms of event type ids. Migrations ride along in the same
        // call: the event types service merges them into the registration for the type they migrate.
        eventStore.eventTypes.register(*(artifacts.eventTypes + artifacts.eventTypeMigrations).toTypedArray())

        // Event sources are independent of event types - routing belongs to the append - so this has
        // no ordering requirement beyond the event store existing. Registration is an upsert.
        // A store that does not support event sources cannot honor declared definitions; fail rather than drop them.
        check(artifacts.eventSources.isEmpty() || eventStore.eventSources !== IEventSources.unsupported) {
            "Event sources are declared but this event store does not support them."
        }
        eventStore.eventSources.register()

        // Reducers and projections register their own read models, tagged with the observer that
        // produces them. Registering those here as well would overwrite that with "no observer", so
        // only the read models nobody produces are registered directly.
        eventStore.readModels.register(*unownedReadModels().toTypedArray())

        eventStore.constraints.register(*instancesOf(artifacts.constraints).toTypedArray())
        eventStore.constraints.registerModelBound(artifacts.eventTypes)
        // Projections come in two shapes: a class that defines one through a builder, registered as an
        // instance, and a read model that declares the events it projects from, registered as a class.
        // A property graph is declared the same two ways - annotated node and edge classes, or an
        // IGraphProjection instance - and registers through the same call.
        val projections: List<Any> = instancesOf(artifacts.projections) + artifacts.modelBoundProjections +
            artifacts.graphElements + instancesOf(artifacts.graphProjections) + artifacts.graphViews
        eventStore.projections.register(*projections.toTypedArray())
        warnIfRefused { eventStore.webhooks.register(*instancesOf(artifacts.webhooks).toTypedArray()) }

        val failures = mutableListOf<ObserverStartFailure>()
        for (reactor in artifacts.reactors) {
            if (reactor in startedReactors || !admitsReactor(reactor)) continue
            try {
                eventStore.reactors.register(activator.activate(reactor))
                startedReactors += reactor
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failures += ObserverStartFailure(reactor.qualifiedName ?: reactor.toString(), e)
            }
        }
        for (reducer in artifacts.reducers) {
            if (reducer in startedReducers) continue
            try {
                eventStore.reducers.register(activator.activate(reducer))
                startedReducers += reducer
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failures += ObserverStartFailure(reducer.qualifiedName ?: reducer.toString(), e)
            }
        }

        // A capture appends events the moment it starts, so like seeding it goes behind every
        // observer that should see them.
        saveCaptures()

        // Seeded events are appended by the kernel the moment the seed lands, so every observer that
        // should see them has to be registered by now.
        warnIfRefused { eventStore.seeding.seed(*instancesOf(artifacts.eventSeeders).toTypedArray()) }
        if (failures.isNotEmpty()) throw ArtifactRegistrationFailed(failures)
    }

    /**
     * Saves every declared capture, and starts the ones that asked to be started.
     *
     * A rejected declaration is reported rather than thrown: one capture the kernel cannot parse or finds
     * invalid must not take the rest of the application's registration down with it, and the messages name
     * the line and column so the cause is obvious.
     */
    private suspend fun saveCaptures() {
        for (captureClass in artifacts.captures) {
            val capture = activator.activate(captureClass) as ICapture

            try {
                saveCapture(capture)
            } catch (refused: ChronicleCommandRejected) {
                // A refused listing and an invalid capture are tolerated here; any other refused save or start
                // still stops the pass.
                when {
                    refused.message.orEmpty().startsWith("Chronicle rejected 'get captures'") -> warnRefused(refused)
                    refused.isInvalidRequest ->
                        System.err.println("[ArtifactRegistrations] Capture '${capture.id}': ${refused.message}")
                    else -> throw refused
                }
            }
        }
    }

    private suspend fun saveCapture(capture: ICapture) {
        when (val result = eventStore.captures.save(capture.id, capture.declaration)) {
            is io.cratis.chronicle.captures.CaptureDeclarationResult.Rejected ->
                System.err.println(
                    "[ArtifactRegistrations] Capture '${capture.id}' was rejected: " +
                        result.messages.joinToString("; ")
                )

            is io.cratis.chronicle.captures.CaptureDeclarationResult.Accepted ->
                if (capture.startOnRegistration) startCapture(capture.id)
        }
    }

    private suspend fun startCapture(id: String) {
        val messages = eventStore.captures.start(id)
        if (messages.isNotEmpty()) {
            System.err.println(
                "[ArtifactRegistrations] Capture '$id' could not be started: " +
                    messages.joinToString("; ")
            )
        }
    }

    /**
     * The read models no reducer or projection produces.
     *
     * A read model that *is* produced by one is registered by that observer instead, which is the only
     * place the observer type and identifier are known.
     */
    private fun unownedReadModels(): List<KClass<*>> {
        val owned = buildSet {
            artifacts.reducers.mapNotNullTo(this) { it.reducedReadModel() }
            artifacts.projections.mapNotNullTo(this) { it.projectedReadModel() }
            addAll(artifacts.modelBoundProjections)
        }
        return artifacts.readModels.filterNot { it in owned }
    }

    private fun instancesOf(types: List<KClass<*>>): List<Any> =
        types.map { activator.activate(it) }

    /**
     * The read model a reducer folds events into, taken from the return type of its first handler —
     * the same rule the reducers service itself applies when registering the reducer.
     */
    private fun KClass<*>.reducedReadModel(): KClass<*>? =
        memberFunctions
            .firstOrNull { fn ->
                val event = fn.parameters.getOrNull(1)?.type?.classifier as? KClass<*>
                event?.hasAnnotation<EventType>() == true
            }
            ?.returnType?.classifier as? KClass<*>

    /** The read model a declarative projection targets, taken from its [IProjectionFor] type argument. */
    private fun KClass<*>.projectedReadModel(): KClass<*>? =
        supertypes
            .firstOrNull { it.classifier == IProjectionFor::class }
            ?.arguments?.firstOrNull()?.type?.classifier as? KClass<*>
}
