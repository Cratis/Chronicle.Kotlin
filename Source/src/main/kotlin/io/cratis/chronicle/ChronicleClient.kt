// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import io.cratis.chronicle.diagnostics.ChronicleTraces
import com.google.protobuf.Empty
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.connection.ChronicleConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.util.concurrent.ConcurrentHashMap

class ChronicleClient internal constructor(
    private val options: ChronicleOptions,
    private val connection: ChronicleConnection,
    private val registrationScope: CoroutineScope
) : IChronicleClient {
    constructor(options: ChronicleOptions) : this(
        options,
        ChronicleConnection(options.connectionString, options.maxReceiveMessageSize)
            .also { it.multiplexObservation = options.multiplexObservation }
            .also { it.openTelemetry = options.openTelemetry }
            // Naming the program is what makes a projection registration something the kernel can report on. The default
            // identifier is the lack of a name, and a name shared by every anonymous program would mix their registrations up.
            .also { it.registrant = options.programIdentifier.takeUnless { name -> name.isBlank() || name == "Unknown" } ?: "" }
            .also { it.connect() },
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    )

    // Built once per client so every event store shares one tracer. Resolving the global
    // OpenTelemetry is deferred to first use, so a client constructed before the SDK is installed
    // still ends up reporting to the real one.
    private val traces = ChronicleTraces(options.openTelemetry)
    private val eventStores = ConcurrentHashMap<String, EventStore>()

    // The names of the branches opened through IBranch.getEventStore, by event store and namespace. A branch event store
    // runs only the reactors that opted in for its name, and the name is not part of the namespace it is addressed as.
    private val branchNames = ConcurrentHashMap<String, BranchName>()

    override fun getEventStore(name: String, namespace: String): EventStore {
        val key = "$name/$namespace"
        return eventStores.computeIfAbsent(key) {
            EventStore(
                name,
                namespace,
                connection.services,
                connection.lifecycle,
                options.defaultSinkTypeId,
                options.artifacts,
                options.artifactActivator,
                options.autoDiscoverAndRegister,
                traces,
                options.readModelNamingPolicy,
                options.defaultGraphSinkTypeId,
                branchNames[key],
                options.observerDeliveryScopes,
                options.appendOutcomeObservers,
                registrationScope
            ).also { eventStore ->
                eventStore.scopeOpener = { scopedNamespace, branch -> openScope(name, scopedNamespace, branch) }
            }
        }
    }

    /**
     * Opens the event store as seen from within a rehearsal or branch of an event store this client created.
     *
     * @param name The name of the event store.
     * @param scopedNamespace The namespace the rehearsal or branch is addressed as.
     * @param branch The name of a branch, deciding which reactors run in it; `null` for a rehearsal.
     */
    private fun openScope(name: String, scopedNamespace: String, branch: BranchName?): IEventStore {
        branch?.let { branchNames.putIfAbsent("$name/$scopedNamespace", it) }
        return getEventStore(name, scopedNamespace)
    }

    override suspend fun getEventStores(): List<String> {
        val request = Empty.getDefaultInstance()
        // An observable query on the kernel side: it streams the whole list again whenever it
        // changes. This asks the question once, so it takes the first answer and unsubscribes.
        val result = connection.services.eventStores.allEventStores(request)
        refuseUnsuccessful(
            "get event stores",
            result.isAuthorized,
            result.authorizationFailureReason,
            result.exceptionMessagesList,
            result.validationResultsList.map { it.message }
        )
        return result.dataList.map { it.name }
    }

    override fun evictEventStores() {
        eventStores.clear()
    }

    override fun dispose() {
        registrationScope.cancel()
        connection.disconnect()
    }
}
