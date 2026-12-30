// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import Cratis.Chronicle.Contracts.EventStores.Eventstores
import io.cratis.chronicle.artifacts.ArtifactActivator
import io.cratis.chronicle.artifacts.ArtifactRegistrations
import io.cratis.chronicle.artifacts.IArtifactActivator
import io.cratis.chronicle.artifacts.IClientArtifacts
import io.cratis.chronicle.artifacts.IRegistrationGate
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.artifacts.retryAutomaticRegistration
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.Branches
import io.cratis.chronicle.branches.IBranches
import io.cratis.chronicle.branches.IBranchesCapability
import io.cratis.chronicle.branches.reactorRunsIn
import io.cratis.chronicle.captures.CapturesService
import io.cratis.chronicle.captures.ICapturesService
import io.cratis.chronicle.compliance.ComplianceService
import io.cratis.chronicle.compliance.IComplianceService
import io.cratis.chronicle.connection.ChronicleServices
import io.cratis.chronicle.diagnostics.ChronicleTraces
import io.cratis.chronicle.constraints.ConstraintsService
import io.cratis.chronicle.constraints.IConstraintsService
import io.cratis.chronicle.events.EventTypesService
import io.cratis.chronicle.events.IEventTypesService
import io.cratis.chronicle.eventSequences.EventLog
import io.cratis.chronicle.eventSequences.EventSequence
import io.cratis.chronicle.eventSequences.EventSequenceId
import io.cratis.chronicle.eventSequences.IAppendOutcomeObserver
import io.cratis.chronicle.eventSequences.IEventSequence
import io.cratis.chronicle.imports.GrpcImportCalls
import io.cratis.chronicle.imports.ImportCalls
import io.cratis.chronicle.eventSources.EventSources
import io.cratis.chronicle.eventSources.IEventSources
import io.cratis.chronicle.eventSources.IEventSourcesCapability
import io.cratis.chronicle.eventStoreSubscriptions.EventStoreSubscriptionsService
import io.cratis.chronicle.eventStoreSubscriptions.IEventStoreSubscriptionsService
import io.cratis.chronicle.externalServices.ExternalServicesService
import io.cratis.chronicle.externalServices.IExternalServicesService
import io.cratis.chronicle.identities.IIdentityManagerService
import io.cratis.chronicle.identities.IdentityManagerService
import io.cratis.chronicle.jobs.IJobsService
import io.cratis.chronicle.jobs.JobsService
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.namespaces.INamespacesService
import io.cratis.chronicle.namespaces.NamespacesService
import io.cratis.chronicle.secrets.ISecrets
import io.cratis.chronicle.secrets.Secrets
import io.cratis.chronicle.webhooks.IWebhooksService
import io.cratis.chronicle.webhooks.WebhooksService
import io.cratis.chronicle.java.BlockingReactorMethodArgumentResolver
import io.cratis.chronicle.java.BlockingReactorMiddleware
import io.cratis.chronicle.java.asArgumentResolver
import io.cratis.chronicle.java.asReactorMiddleware
import io.cratis.chronicle.observation.FailedPartitions
import io.cratis.chronicle.observation.IFailedPartitions
import io.cratis.chronicle.observation.IObserverDeliveryScope
import io.cratis.chronicle.observation.IObservers
import io.cratis.chronicle.observation.IReactorMethodArgumentResolver
import io.cratis.chronicle.observation.IReactorMiddleware
import io.cratis.chronicle.observation.IReactorsService
import io.cratis.chronicle.observation.IReducersService
import io.cratis.chronicle.observation.Observers
import io.cratis.chronicle.patterns.IPatterns
import io.cratis.chronicle.patterns.IPatternsCapability
import io.cratis.chronicle.patterns.Patterns
import io.cratis.chronicle.observation.ReactorMethodArguments
import io.cratis.chronicle.observation.ReactorMiddlewares
import io.cratis.chronicle.observation.ReactorsService
import io.cratis.chronicle.observation.ReadModelArgument
import io.cratis.chronicle.observation.ReducersService
import io.cratis.chronicle.projections.IProjectionsService
import io.cratis.chronicle.projections.ProjectionsService
import io.cratis.chronicle.connection.ConnectionLifecycle
import io.cratis.chronicle.connection.ChronicleConnectionFailed
import io.cratis.chronicle.readModels.DefaultReadModelNamingPolicy
import io.cratis.chronicle.readModels.IReadModelsService
import io.cratis.chronicle.readModels.ReadModelNamingPolicy
import io.cratis.chronicle.readModels.ReadModelsService
import io.cratis.chronicle.seeding.EventSeedingService
import io.cratis.chronicle.seeding.IEventSeedingService
import io.cratis.chronicle.transactions.UnitOfWorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * An event store, and everything you can do with it.
 *
 * @param name The name of the event store.
 * @param namespace The namespace within the event store.
 * @param services The gRPC stubs to talk to the kernel through.
 * @param lifecycle Tracks whether the client is connected, and under which connection id.
 * @param defaultSinkTypeId The sink read models are persisted to by default.
 * @param artifacts What the application consists of. Only consulted when [autoDiscoverAndRegister] is on.
 * @param artifactActivator Creates the instances for discovered artifacts.
 * @param traces Produces the spans the client reports.
 * @param autoDiscoverAndRegister Whether to register every artifact automatically on connect. Off by
 *   default here so that constructing an event store directly never reaches out to the kernel on its
 *   own; [ChronicleClient] turns it on from [ChronicleOptions.autoDiscoverAndRegister].
 * @param readModelNamingPolicy Names the container each read model is stored in, from
 *   [ChronicleOptions.readModelNamingPolicy].
 * @param defaultGraphSinkTypeId The sink graph projections are stored in, from
 *   [ChronicleOptions.defaultGraphSinkTypeId].
 * @param runsInBranch The name of the branch this event store is, deciding which reactors run in it, or `null` when it
 *   is not opened as a branch. Reactors in a branch run only when annotated with
 *   [io.cratis.chronicle.branches.RunsInBranch] for its name.
 * @param observerDeliveryScopes The scopes every reactor and reducer delivery runs in, from
 *   [ChronicleOptions.observerDeliveryScopes].
 * @param appendOutcomeObservers The observers that see the outcome of every append before it returns, from
 *   [ChronicleOptions.appendOutcomeObservers].
 * @param registrationScope Owns the automatic registration coroutine.
 */
class EventStore internal constructor(
    override val name: String,
    override val namespace: String,
    private val services: ChronicleServices,
    private val lifecycle: ConnectionLifecycle,
    private val defaultSinkTypeId: String,
    private val artifacts: IClientArtifacts,
    private val artifactActivator: IArtifactActivator,
    private val autoDiscoverAndRegister: Boolean,
    private val traces: ChronicleTraces,
    private val readModelNamingPolicy: ReadModelNamingPolicy,
    private val defaultGraphSinkTypeId: String,
    private val runsInBranch: BranchName?,
    private val observerDeliveryScopes: List<IObserverDeliveryScope> = emptyList(),
    private val appendOutcomeObservers: List<IAppendOutcomeObserver> = emptyList(),
    registrationScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : IEventStore, IEventSourcesCapability, IPatternsCapability, IBranchesCapability {
    /** Creates an event store that is not opened as a branch. */
    constructor(
        name: String,
        namespace: String,
        services: ChronicleServices,
        lifecycle: ConnectionLifecycle,
        defaultSinkTypeId: String,
        artifacts: IClientArtifacts,
        artifactActivator: IArtifactActivator,
        autoDiscoverAndRegister: Boolean,
        traces: ChronicleTraces,
        readModelNamingPolicy: ReadModelNamingPolicy,
        defaultGraphSinkTypeId: String
    ) : this(
        name,
        namespace,
        services,
        lifecycle,
        defaultSinkTypeId,
        artifacts,
        artifactActivator,
        autoDiscoverAndRegister,
        traces,
        readModelNamingPolicy,
        defaultGraphSinkTypeId,
        null
    )

    /** Creates an event store that stores graphs in the default graph sink of the kernel. */
    constructor(
        name: String,
        namespace: String,
        services: ChronicleServices,
        lifecycle: ConnectionLifecycle,
        defaultSinkTypeId: String,
        artifacts: IClientArtifacts,
        artifactActivator: IArtifactActivator,
        autoDiscoverAndRegister: Boolean,
        traces: ChronicleTraces,
        readModelNamingPolicy: ReadModelNamingPolicy
    ) : this(
        name,
        namespace,
        services,
        lifecycle,
        defaultSinkTypeId,
        artifacts,
        artifactActivator,
        autoDiscoverAndRegister,
        traces,
        readModelNamingPolicy,
        io.cratis.chronicle.sinks.WellKnownSinkTypes.NEO4J
    )

    /** Creates an event store that names read model containers after the read model identifier. */
    constructor(
        name: String,
        namespace: String,
        services: ChronicleServices,
        lifecycle: ConnectionLifecycle,
        defaultSinkTypeId: String = io.cratis.chronicle.sinks.WellKnownSinkTypes.MONGODB,
        artifacts: IClientArtifacts = KnownClientArtifacts.empty,
        artifactActivator: IArtifactActivator = ArtifactActivator,
        autoDiscoverAndRegister: Boolean = false,
        traces: ChronicleTraces = ChronicleTraces.default
    ) : this(
        name,
        namespace,
        services,
        lifecycle,
        defaultSinkTypeId,
        artifacts,
        artifactActivator,
        autoDiscoverAndRegister,
        traces,
        DefaultReadModelNamingPolicy,
        io.cratis.chronicle.sinks.WellKnownSinkTypes.NEO4J
    )

    private val registrations = ArtifactRegistrations(this, artifacts, artifactActivator).also {
        // A branch is for trying things out without effects: no reactor runs in it unless it opts in for the branch name.
        // Decided here, before the registration below can start, so a reactor never starts in a branch by accident.
        it.admitsReactor = { reactor -> reactorRunsIn(namespace, runsInBranch, reactor) }
    }

    /**
     * Opens the event store as seen from within a rehearsal or branch of this one, given the namespace it is addressed
     * as and, for a branch, its name. Set by the [ChronicleClient] that created the event store.
     */
    @Volatile
    internal var scopeOpener: ((String, BranchName?) -> IEventStore)? = null

    override val branches: IBranches by lazy {
        Branches(name, namespace, services.branches) { scopeOpener }
    }

    override val unitOfWorkManager: UnitOfWorkManager = UnitOfWorkManager(this)

    /**
     * Held shut until the first registration pass is through, so the first append after
     * `getEventStore` cannot outrun the event type registration it depends on.
     */
    private val registrationGate = IRegistrationGate { awaitRegistration() }

    private val importCalls: ImportCalls by lazy { GrpcImportCalls(services.imports) }

    override val eventLog: IEventLog by lazy {
        EventLog(name, namespace, services.eventSequences, unitOfWorkManager, traces, registrationGate, eventSources).also {
            it.resolveConstraintMessage = (constraints as ConstraintsService)::resolveMessageFor
            it.importCalls = importCalls
            it.advertisedCapabilities = { services.advertisedCapabilities() }
            it.appendOutcomeObservers = appendOutcomeObservers
            it.branches = branches
        }
    }

    // ReadModelsService is shared so that reducers and projections can auto-register their read
    // models with the correct observer type without the caller having to set it on @ReadModel.
    private val readModelsService: ReadModelsService by lazy {
        ReadModelsService(
            name,
            namespace,
            services.readModels,
            services.materializedReadModels,
            services.readModelExplorer,
            services.compliance,
            defaultSinkTypeId,
            readModelNamingPolicy
        ).also { it.resolveEventSequence = ::getEventSequence }
    }

    override val readModels: IReadModelsService get() = readModelsService

    override val reactors: IReactorsService by lazy {
        ReactorsService(
            name,
            namespace,
            lifecycle,
            services.reactors,
            eventLog,
            ReactorMiddlewares(discoveredMiddlewares()),
            ReactorMethodArguments(discoveredArgumentResolvers() + ReadModelArgument(readModelsService)),
            traces,
            services::observeReactor
        ).also { it.deliveryScopes = observerDeliveryScopes }
    }

    /**
     * The middlewares wrapped around every reactor handler, in the order they were discovered.
     *
     * Unlike the artifacts declared to the kernel, these are created here rather than by
     * [ArtifactRegistrations] - they are never registered anywhere, they simply take part in
     * dispatch, and the reactors service needs them before the first event arrives.
     */
    private fun discoveredMiddlewares(): List<IReactorMiddleware> =
        artifacts.reactorMiddlewares.map { middlewareClass ->
            when (val instance = artifactActivator.activate(middlewareClass)) {
                is IReactorMiddleware -> instance
                is BlockingReactorMiddleware -> instance.asReactorMiddleware()
                else -> throw IllegalStateException(
                    "'${middlewareClass.simpleName}' was discovered as a reactor middleware but is neither " +
                        "an IReactorMiddleware nor a BlockingReactorMiddleware"
                )
            }
        }

    /**
     * The resolvers consulted for handler parameters past the event.
     *
     * Discovered ones come first so an application can take over a parameter the built-in read model
     * resolver would otherwise claim.
     */
    private fun discoveredArgumentResolvers(): List<IReactorMethodArgumentResolver> =
        artifacts.reactorArgumentResolvers.map { resolverClass ->
            when (val instance = artifactActivator.activate(resolverClass)) {
                is IReactorMethodArgumentResolver -> instance
                is BlockingReactorMethodArgumentResolver -> instance.asArgumentResolver()
                else -> throw IllegalStateException(
                    "'${resolverClass.simpleName}' was discovered as a reactor argument resolver but is " +
                        "neither an IReactorMethodArgumentResolver nor a BlockingReactorMethodArgumentResolver"
                )
            }
        }

    override val secrets: ISecrets by lazy {
        Secrets(name, namespace, services.secrets, ::ensureEventStore)
    }

    override val captures: ICapturesService by lazy {
        CapturesService(name, services.captures, namespace)
    }

    override val failedPartitions: IFailedPartitions by lazy {
        FailedPartitions(name, namespace, services.failedPartitions, services.observers)
    }

    override val observers: IObservers by lazy {
        Observers(name, namespace, services.observers)
    }

    override val reducers: IReducersService by lazy {
        ReducersService(
            name, namespace, lifecycle, services.reducers, defaultSinkTypeId, readModelsService, traces, services::observeReducer
        ).also { it.deliveryScopes = observerDeliveryScopes }
    }

    override val projections: IProjectionsService by lazy {
        ProjectionsService(name, services.projections, readModelsService, namespace, services.registrant).also {
            it.graphSinkTypeId = defaultGraphSinkTypeId
        }
    }

    override val constraints: IConstraintsService by lazy {
        ConstraintsService(name, services.constraints)
    }

    override val seeding: IEventSeedingService by lazy {
        EventSeedingService(name, namespace, services.eventSeeding)
    }

    override val compliance: IComplianceService by lazy {
        ComplianceService(name, namespace, services.compliance)
    }

    override val eventSources: IEventSources by lazy {
        EventSources(name, services.eventSources, artifacts)
    }

    override val patterns: IPatterns by lazy {
        Patterns(name, namespace, services.patterns)
    }

    override val eventTypes: IEventTypesService by lazy {
        EventTypesService(name, services.eventTypes) { services.kernelVersion() }
    }

    override val namespaces: INamespacesService by lazy {
        NamespacesService(name, services.namespaces)
    }

    override val externalServices: IExternalServicesService by lazy {
        ExternalServicesService(name, services.externalServices, ::ensureEventStore)
    }

    override val jobs: IJobsService by lazy {
        JobsService(name, namespace, services.jobs)
    }

    override val eventStoreSubscriptions: IEventStoreSubscriptionsService by lazy {
        EventStoreSubscriptionsService(name, services.eventStoreSubscriptions, eventTypes)
    }

    override val webhooks: IWebhooksService by lazy {
        WebhooksService(name, services.webhooks)
    }

    override val identities: IIdentityManagerService by lazy {
        IdentityManagerService(name, namespace, services.identities)
    }

    private val eventSequences = ConcurrentHashMap<EventSequenceId, IEventSequence>()

    private val automaticRegistrationState = MutableStateFlow(false)

    /**
     * Whether automatic artifact registration has succeeded on the current connection. Starts false and
     * resets on disconnect or client disposal. It stays false while registration is disabled, pending,
     * retrying or unsuccessful. Unlike [awaitRegistration], it requires a successful pass, not merely an attempt.
     * Manual calls to [registerAll] do not change this state.
     */
    val automaticRegistrationCompleted: StateFlow<Boolean> = automaticRegistrationState.asStateFlow()

    init {
        if (autoDiscoverAndRegister) {
            registrationScope.launch {
                try {
                    lifecycle.state.collectLatest { connection ->
                        automaticRegistrationState.value = false
                        if (connection.isConnected) {
                            automaticRegistrationState.value = retryAutomaticRegistration { registerAutomatically() }
                        }
                    }
                } finally {
                    automaticRegistrationState.value = false
                }
            }
        }
    }

    private suspend fun registerAutomatically() {
        try {
            registerAll()
        } finally {
            // Ensuring the store is part of the attempt, even if it fails before any artifact is registered.
            registrations.completeInitialAttempt()
        }
    }

    override suspend fun registerAll() {
        ensureEventStore()
        registrations.registerAll()
    }

    private suspend fun ensureEventStore() {
        val result = services.eventStores.ensureEventStore(
            Eventstores.EnsureEventStoreRequest.newBuilder().setName(name).build()
        )
        warnIfRefused {
            refuseUnsuccessful(
                "ensure event store",
                result.isAuthorized,
                result.authorizationFailureReason,
                result.exceptionMessagesList,
                result.validationResultsList.map { it.message }
            )
        }
    }

    override suspend fun awaitRegistration() {
        if (!autoDiscoverAndRegister) return
        // Both the first pass and a rejected connection must wake a pending append.
        // A successful pass does not hide a later authentication failure from new callers.
        val failure = merge(
            flow<Throwable?> { registrations.completed.await(); emit(null) },
            lifecycle.terminalFailure.filterNotNull()
        ).first()
        (failure ?: lifecycle.terminalFailure.value)?.let { throw ChronicleConnectionFailed(it) }
    }

    override fun getEventSequence(id: EventSequenceId): IEventSequence =
        // The default event log is special-cased so that anything resolving it by id - such as a
        // UnitOfWork committing staged events - gets the same instance as `eventLog`, sharing its
        // appendOperations flow and transactional wiring rather than a disconnected duplicate.
        if (id == EventSequenceId.eventLog) {
            eventLog
        } else {
            eventSequences.getOrPut(id) {
                EventSequence(id, name, namespace, services.eventSequences, traces, registrationGate, eventSources).also {
                    it.resolveConstraintMessage = (constraints as ConstraintsService)::resolveMessageFor
                    it.importCalls = importCalls
                    it.advertisedCapabilities = { services.advertisedCapabilities() }
                    it.appendOutcomeObservers = appendOutcomeObservers
                }
            }
        }
}
