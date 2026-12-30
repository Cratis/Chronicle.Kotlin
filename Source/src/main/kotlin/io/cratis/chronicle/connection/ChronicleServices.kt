// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import Cratis.Chronicle.Contracts.Branches.BranchesGrpcKt
import Cratis.Chronicle.Contracts.Captures.CapturesGrpcKt
import Cratis.Chronicle.Contracts.EventSources.EventSourcesGrpcKt
import Cratis.Chronicle.Contracts.Clients.ConnectionServiceGrpcKt
import Cratis.Chronicle.Contracts.Compliance.ComplianceGrpcKt
import Cratis.Chronicle.Contracts.Events.Constraints.ConstraintsGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.Sequences.EventSequencesGrpcKt
import Cratis.Chronicle.Contracts.EventStores.EventStoresGrpcKt
import Cratis.Chronicle.Contracts.ExternalServices.ExternalServicesGrpcKt
import Cratis.Chronicle.Contracts.Identities.IdentitiesGrpcKt
import Cratis.Chronicle.Contracts.Imports.ImportsGrpcKt
import Cratis.Chronicle.Contracts.Jobs.JobsGrpcKt
import Cratis.Chronicle.Contracts.Namespaces.NamespacesGrpcKt
import Cratis.Chronicle.Contracts.Observation.EventStoreSubscriptions.EventStoreSubscriptionsGrpcKt
import Cratis.Chronicle.Contracts.Observation.FailedPartitionsGrpcKt
import Cratis.Chronicle.Contracts.Observation.ObserversGrpcKt
import Cratis.Chronicle.Contracts.Observation.Multiplexed.MultiplexedObservationGrpcKt
import Cratis.Chronicle.Contracts.Observation.Reactors.ObservationReactors
import Cratis.Chronicle.Contracts.Observation.Reactors.ReactorsGrpcKt
import Cratis.Chronicle.Contracts.Observation.Reducers.ObservationReducers
import Cratis.Chronicle.Contracts.Observation.Reducers.ReducersGrpcKt
import Cratis.Chronicle.Contracts.Observation.Webhooks.WebhooksGrpcKt
import Cratis.Chronicle.Contracts.Patterns.PatternsGrpcKt
import Cratis.Chronicle.Contracts.Projections.ProjectionsGrpcKt
import Cratis.Chronicle.Contracts.ReadModelExplorer.ReadModelExplorerGrpcKt
import Cratis.Chronicle.Contracts.ReadModels.MaterializedReadModelsGrpcKt
import Cratis.Chronicle.Contracts.ReadModels.ReadModelsGrpcKt
import Cratis.Chronicle.Contracts.Secrets.SecretsGrpcKt
import Cratis.Chronicle.Contracts.Seeding.EventSeedingGrpcKt
import io.cratis.chronicle.observation.MultiplexedObservation
import kotlinx.coroutines.flow.Flow

class ChronicleServices(channel: io.grpc.Channel) {
    /** What the kernel advertised on the channel in use; nothing when the compatibility check was skipped. */
    @Volatile
    var advertisedCapabilities: () -> Set<String> = { emptySet() }

    internal var kernelVersion: () -> String? = { null }

    val connection: ConnectionServiceGrpcKt.ConnectionServiceCoroutineStub =
        ConnectionServiceGrpcKt.ConnectionServiceCoroutineStub(channel)
    val eventStores: EventStoresGrpcKt.EventStoresCoroutineStub =
        EventStoresGrpcKt.EventStoresCoroutineStub(channel)
    val eventSequences: EventSequencesGrpcKt.EventSequencesCoroutineStub =
        EventSequencesGrpcKt.EventSequencesCoroutineStub(channel)
    val reactors: ReactorsGrpcKt.ReactorsCoroutineStub =
        ReactorsGrpcKt.ReactorsCoroutineStub(channel)
    val reducers: ReducersGrpcKt.ReducersCoroutineStub =
        ReducersGrpcKt.ReducersCoroutineStub(channel)
    val projections: ProjectionsGrpcKt.ProjectionsCoroutineStub =
        ProjectionsGrpcKt.ProjectionsCoroutineStub(channel)
    val constraints: ConstraintsGrpcKt.ConstraintsCoroutineStub =
        ConstraintsGrpcKt.ConstraintsCoroutineStub(channel)
    val eventSeeding: EventSeedingGrpcKt.EventSeedingCoroutineStub =
        EventSeedingGrpcKt.EventSeedingCoroutineStub(channel)
    val readModels: ReadModelsGrpcKt.ReadModelsCoroutineStub =
        ReadModelsGrpcKt.ReadModelsCoroutineStub(channel)
    val materializedReadModels: MaterializedReadModelsGrpcKt.MaterializedReadModelsCoroutineStub =
        MaterializedReadModelsGrpcKt.MaterializedReadModelsCoroutineStub(channel)
    val readModelExplorer: ReadModelExplorerGrpcKt.ReadModelExplorerCoroutineStub =
        ReadModelExplorerGrpcKt.ReadModelExplorerCoroutineStub(channel)
    val compliance: ComplianceGrpcKt.ComplianceCoroutineStub =
        ComplianceGrpcKt.ComplianceCoroutineStub(channel)
    val eventTypes: EventTypesGrpcKt.EventTypesCoroutineStub =
        EventTypesGrpcKt.EventTypesCoroutineStub(channel)
    val namespaces: NamespacesGrpcKt.NamespacesCoroutineStub =
        NamespacesGrpcKt.NamespacesCoroutineStub(channel)
    val externalServices: ExternalServicesGrpcKt.ExternalServicesCoroutineStub =
        ExternalServicesGrpcKt.ExternalServicesCoroutineStub(channel)
    val jobs: JobsGrpcKt.JobsCoroutineStub =
        JobsGrpcKt.JobsCoroutineStub(channel)
    val eventStoreSubscriptions: EventStoreSubscriptionsGrpcKt.EventStoreSubscriptionsCoroutineStub =
        EventStoreSubscriptionsGrpcKt.EventStoreSubscriptionsCoroutineStub(channel)
    val webhooks: WebhooksGrpcKt.WebhooksCoroutineStub =
        WebhooksGrpcKt.WebhooksCoroutineStub(channel)
    val identities: IdentitiesGrpcKt.IdentitiesCoroutineStub =
        IdentitiesGrpcKt.IdentitiesCoroutineStub(channel)
    val observers: ObserversGrpcKt.ObserversCoroutineStub =
        ObserversGrpcKt.ObserversCoroutineStub(channel)
    val failedPartitions: FailedPartitionsGrpcKt.FailedPartitionsCoroutineStub =
        FailedPartitionsGrpcKt.FailedPartitionsCoroutineStub(channel)
    val eventSources: EventSourcesGrpcKt.EventSourcesCoroutineStub =
        EventSourcesGrpcKt.EventSourcesCoroutineStub(channel)
    val captures: CapturesGrpcKt.CapturesCoroutineStub =
        CapturesGrpcKt.CapturesCoroutineStub(channel)
    val imports: ImportsGrpcKt.ImportsCoroutineStub =
        ImportsGrpcKt.ImportsCoroutineStub(channel)
    val patterns: PatternsGrpcKt.PatternsCoroutineStub =
        PatternsGrpcKt.PatternsCoroutineStub(channel)
    val branches: BranchesGrpcKt.BranchesCoroutineStub =
        BranchesGrpcKt.BranchesCoroutineStub(channel)
    val secrets: SecretsGrpcKt.SecretsCoroutineStub =
        SecretsGrpcKt.SecretsCoroutineStub(channel)

    /**
     * Who this client registers projections as, so the kernel can say when it has applied them. Empty when the program
     * did not identify itself, in which case a registration is not waited for.
     */
    internal var registrant: String = ""

    /**
     * Chooses, for every observation stream a reactor or reducer opens, between the one call all of them can
     * share and a call of their own.
     */
    internal val multiplexedObservation: MultiplexedObservation =
        MultiplexedObservation(MultiplexedObservationGrpcKt.MultiplexedObservationCoroutineStub(channel))

    /** Opens the observation stream of a reactor: over the shared call when the kernel supports it. */
    internal fun observeReactor(
        requests: Flow<ObservationReactors.ReactorMessage>
    ): Flow<ObservationReactors.EventsToObserve> = multiplexedObservation.reactor(requests) { reactors.observe(it) }

    /** Opens the observation stream of a reducer: over the shared call when the kernel supports it. */
    internal fun observeReducer(
        requests: Flow<ObservationReducers.ReducerMessage>
    ): Flow<ObservationReducers.ReduceOperationMessage> = multiplexedObservation.reducer(requests) { reducers.observe(it) }
}
