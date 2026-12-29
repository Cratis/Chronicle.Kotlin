// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle

import Cratis.Chronicle.Contracts.Branches.BranchesGrpcKt
import Cratis.Chronicle.Contracts.Branches.BranchesOuterClass
import Cratis.Chronicle.Contracts.Clients.Clients
import Cratis.Chronicle.Contracts.Clients.ConnectionServiceGrpcKt
import Cratis.Chronicle.Contracts.EventStores.EventStoresGrpcKt
import Cratis.Chronicle.Contracts.EventStores.Eventstores
import com.google.protobuf.Empty
import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.RehearsalName
import io.cratis.chronicle.connection.ChronicleConnectionString
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.grpc.BindableService
import io.grpc.Grpc
import io.grpc.InsecureServerCredentials
import io.grpc.Server
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ChronicleClientTests {

    private var server: Server? = null
    private var client: ChronicleClient? = null

    @AfterEach
    fun tearDown() {
        client?.dispose()
        server?.shutdownNow()
    }

    private fun startServerWithEventStores(names: List<String>, vararg services: BindableService): Server {
        val impl = object : EventStoresGrpcKt.EventStoresCoroutineImplBase() {
            override suspend fun allEventStores(request: Empty): Eventstores.QueryResult_IEnumerable_EventStoreNamesResponse =
                Eventstores.QueryResult_IEnumerable_EventStoreNamesResponse.newBuilder()
                    .addAllData(names.map { Eventstores.EventStoreNamesResponse.newBuilder().setName(it).build() })
                    .setIsAuthorized(true)
                    .build()
        }
        return startServer(impl, *services)
    }

    private fun startServer(impl: BindableService, vararg services: BindableService): Server {
        return Grpc.newServerBuilderForPort(0, InsecureServerCredentials.create())
            .addService(impl)
            .also { builder -> services.forEach { builder.addService(it) } }
            .addService(object : ConnectionServiceGrpcKt.ConnectionServiceCoroutineImplBase() {
                override suspend fun checkCompatibility(request: Clients.CompatibilityRequest): Clients.CompatibilityResponse =
                    Clients.CompatibilityResponse.newBuilder().setIsCompatible(true).build()
            })
            .build()
            .start()
            .also { server = it }
    }

    private fun clientFor(port: Int): ChronicleClient {
        val connectionString = ChronicleConnectionString.parse("chronicle://localhost:$port?disableTls=true")
        return ChronicleClient(ChronicleOptions(connectionString)).also { client = it }
    }

    @Test
    fun `rejects an API key at client construction instead of silently omitting credentials`() {
        val options = ChronicleOptions(ChronicleConnectionString.parse("chronicle://localhost:1?apiKey=test"))

        val error = assertThrows(IllegalArgumentException::class.java) { ChronicleClient(options) }

        assertTrue(error.message!!.contains("API key authentication is not supported by the Chronicle kernel"))
        assertTrue(error.message!!.contains("client id and secret"))
    }

    @ParameterizedTest
    @EnumSource(Refusal::class)
    fun `getEventStores throws with the kernel's reason when refused`(refusal: Refusal) {
        val answer = Eventstores.QueryResult_IEnumerable_EventStoreNamesResponse.newBuilder()
            .setIsAuthorized(refusal != Refusal.UNAUTHORIZED)
        when (refusal) {
            Refusal.UNAUTHORIZED -> Unit
            Refusal.EXCEPTION -> answer.addExceptionMessages(refusal.reason)
            Refusal.VALIDATION ->
                answer.addValidationResults(Eventstores.ValidationResult.newBuilder().setMessage(refusal.reason))
        }
        val impl = object : EventStoresGrpcKt.EventStoresCoroutineImplBase() {
            override suspend fun allEventStores(request: Empty) = answer.build()
        }
        val client = clientFor(startServer(impl).port)

        val error = assertThrows(ChronicleCommandRejected::class.java) { runBlocking { client.getEventStores() } }

        val reason = if (refusal == Refusal.UNAUTHORIZED) "not authorized" else refusal.reason
        assertTrue(error.message!!.contains(reason), error.message)
    }

    @Test
    fun `getEventStores lists every event store known to the kernel, not just cached ones`() = runBlocking {
        val server = startServerWithEventStores(listOf("store-one", "store-two"))
        val client = clientFor(server.port)

        val stores = client.getEventStores()

        assertEquals(listOf("store-one", "store-two"), stores)
    }

    @Test
    fun `evictEventStores clears the cache so a subsequent getEventStore returns a fresh instance`() {
        val server = startServerWithEventStores(emptyList())
        val client = clientFor(server.port)

        val first = client.getEventStore("my-store")
        val second = client.getEventStore("my-store")
        assertSame(first, second, "getEventStore should return the cached instance before eviction")

        client.evictEventStores()

        val third = client.getEventStore("my-store")
        assertNotSame(first, third, "getEventStore should return a fresh instance after eviction")
    }

    @Test
    fun `a rehearsal and a branch open as event stores of this client, in the namespaces they are addressed as`() = runBlocking {
        val branches = object : BranchesGrpcKt.BranchesCoroutineImplBase() {
            override suspend fun getBranch(
                request: BranchesOuterClass.GetBranchRequest,
            ): BranchesOuterClass.QueryResult_BranchInformationResponse =
                BranchesOuterClass.QueryResult_BranchInformationResponse.newBuilder()
                    .setIsAuthorized(true)
                    .setData(
                        BranchesOuterClass.BranchInformationResponse.newBuilder()
                            .setName(request.name)
                            .setId(request.id)
                            .setKind(BranchesOuterClass.BranchKind.Branch)
                            .setNamespace("${request.namespace}~main~abcdefghij")
                    )
                    .build()
        }
        val server = startServerWithEventStores(emptyList(), branches)
        val client = clientFor(server.port)
        val store = client.getEventStore("my-store")

        val rehearsal = store.branches.forRehearsal(RehearsalName("Staging"))
        val branch = store.branches.get(BranchName("Simulation"), BranchId("sim-1"))!!.getEventStore()

        assertSame(client.getEventStore("my-store", "Default~staging"), rehearsal)
        assertSame(client.getEventStore("my-store", "Default~main~abcdefghij"), branch)
    }
}
