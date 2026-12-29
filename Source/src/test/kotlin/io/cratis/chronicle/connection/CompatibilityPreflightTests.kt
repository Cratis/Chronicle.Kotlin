// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.connection

import Cratis.Chronicle.Contracts.Clients.Clients
import Cratis.Chronicle.Contracts.Clients.ConnectionServiceGrpcKt
import Cratis.Chronicle.Contracts.EventStores.EventStoresGrpcKt
import Cratis.Chronicle.Contracts.EventStores.Eventstores
import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import Cratis.Chronicle.Contracts.Sequences.EventSequencesGrpcKt
import Cratis.Chronicle.Contracts.Sequences.Sequences
import com.google.gson.JsonParser
import com.google.protobuf.Empty
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.events.EventType
import io.grpc.Grpc
import io.grpc.InsecureServerCredentials
import io.grpc.Server
import io.grpc.Status
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.util.concurrent.atomic.AtomicInteger

@EventType
private data class ProductDescriptionUpdated(val note: String?)

class CompatibilityPreflightTests {
    private lateinit var server: Server
    private lateinit var connection: ChronicleConnection
    private val checks = AtomicInteger()
    private val writes = AtomicInteger()
    private val sessions = AtomicInteger()
    private val endFirstSession = CompletableDeferred<Unit>()
    private val reconnectPreflight = CompletableDeferred<Unit>()
    private val completeReconnectPreflight = CompletableDeferred<Unit>()
    private val registrations = Channel<Eventtypes.EventTypeRegistration>(Channel.UNLIMITED)
    @Volatile private var serverVersion: String? = null
    @Volatile private var holdReconnectPreflight = false
    @Volatile private var compatible = true
    @Volatile private var unavailable = false
    @Volatile private var contradictory = false
    @Volatile private var refuseMarkers = false

    @BeforeEach
    fun establish() {
        server = Grpc.newServerBuilderForPort(0, InsecureServerCredentials.create())
            .addService(object : ConnectionServiceGrpcKt.ConnectionServiceCoroutineImplBase() {
                override suspend fun checkCompatibility(request: Clients.CompatibilityRequest): Clients.CompatibilityResponse {
                    val check = checks.incrementAndGet()
                    assertFalse(request.descriptorSet.isEmpty)
                    if (unavailable) throw Status.UNAVAILABLE.asRuntimeException()
                    if (check == 2 && holdReconnectPreflight) {
                        reconnectPreflight.complete(Unit)
                        completeReconnectPreflight.await()
                    }
                    return Clients.CompatibilityResponse.newBuilder().setIsCompatible(compatible)
                        .apply {
                            if (!compatible || contradictory) addIncompatibilities("unsupported contract")
                            this@CompatibilityPreflightTests.serverVersion?.let(::setServerVersion)
                        }.build()
                }

                override fun connect(request: Clients.ConnectRequest) = flow {
                    val firstSession = sessions.incrementAndGet() == 1
                    emit(Clients.ConnectionKeepAlive.getDefaultInstance())
                    if (firstSession) endFirstSession.await() else awaitCancellation()
                }

                override suspend fun connectionKeepAlive(request: Clients.ConnectionKeepAlive): Empty =
                    Empty.getDefaultInstance()
            })
            .addService(object : EventStoresGrpcKt.EventStoresCoroutineImplBase() {
                override suspend fun ensureEventStore(request: Eventstores.EnsureEventStoreRequest): Eventstores.CommandResult =
                    Eventstores.CommandResult.newBuilder().setIsAuthorized(true).build()
            })
            .addService(object : EventTypesGrpcKt.EventTypesCoroutineImplBase() {
                override suspend fun registerEventTypes(request: Eventtypes.RegisterEventTypesRequest): Eventtypes.CommandResult {
                    val registration = request.typesList.single()
                    registrations.send(registration)
                    return Eventtypes.CommandResult.newBuilder().setIsAuthorized(true)
                        .apply {
                            if (refuseMarkers && registration.schema.contains("\"?\"")) addExceptionMessages("the schema changed")
                        }.build()
                }

                override suspend fun registerSingleEventType(request: Eventtypes.RegisterSingleEventTypeRequest): Eventtypes.CommandResult {
                    registrations.send(request.type)
                    return Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()
                }
            })
            .addService(object : EventSequencesGrpcKt.EventSequencesCoroutineImplBase() {
                override suspend fun append(request: Sequences.AppendRequest): Sequences.CommandResult_AppendResponse {
                    writes.incrementAndGet()
                    return Sequences.CommandResult_AppendResponse.newBuilder().setIsAuthorized(true).build()
                }
            }).build().start()
        connection = createConnection()
    }

    private fun createConnection(skipKeepAlive: Boolean = false) = ChronicleConnection(ChronicleConnectionString.parse(
        "chronicle://127.0.0.1:${server.port}?disableTls=true&skipKeepAlive=$skipKeepAlive"))

    @AfterEach
    fun destroy() {
        connection.close()
        server.shutdownNow()
    }

    @Test
    fun `direct writes cannot bypass an incompatible channel`() = runBlocking {
        compatible = false
        val failure = assertThrows(ChronicleServerIncompatible::class.java) { connection.services }
        assertTrue(failure.message!!.contains(" is incompatible"))
        assertEquals(0, writes.get())
        assertEquals(1, checks.get())
    }

    @Test
    fun `concurrent first users share one successful channel check`() = runBlocking {
        (1..8).map { async(Dispatchers.IO) {
            connection.services.eventSequences.append(Sequences.AppendRequest.getDefaultInstance())
        } }.awaitAll()
        assertEquals(1, checks.get())
        assertEquals(8, writes.get())
    }

    @Test
    fun `unavailable verification remains retryable without writing first`() = runBlocking {
        unavailable = true
        assertThrows(Exception::class.java) { connection.services }
        assertEquals(0, writes.get())
        unavailable = false
        connection.services.eventSequences.append(Sequences.AppendRequest.getDefaultInstance())
        assertEquals(2, checks.get())
        assertEquals(1, writes.get())
    }

    @Test
    fun `a contradictory verdict cannot permit a write`() {
        contradictory = true
        assertThrows(ChronicleServerIncompatible::class.java) { connection.services }
        assertEquals(0, writes.get())
    }

    @ParameterizedTest
    @CsvSource(
        ",",
        "not-a-version,",
        "19.226.1-preview,",
        "19.300.0-x,",
        "19.226.0,",
        "19.226.1, ?",
        "19.269.0+build.1, ?"
    )
    fun `only a supported kernel version receives nullable property markers`(version: String?, marker: String?) = runBlocking {
        serverVersion = version
        createConnection(skipKeepAlive = true).use { client ->
            val store = EventStore("products", "default", client.services, client.lifecycle)
            store.eventTypes.registerSingle(ProductDescriptionUpdated::class)
            assertRegistrationMarker(marker)
            assertEquals(1, checks.get())
        }
    }

    @Test
    fun `registration drops nullable property markers during a reconnect and after a downgrade`() = runBlocking {
        serverVersion = "19.226.1"
        holdReconnectPreflight = true
        val store = EventStore("products", "default", connection.services, connection.lifecycle)
        withTimeout(10_000) {
            val originalConnectionId = connection.lifecycle.connections().first()
            store.eventTypes.register(ProductDescriptionUpdated::class)
            assertRegistrationMarker("?")

            serverVersion = "19.226.0"
            endFirstSession.complete(Unit)
            reconnectPreflight.await()
            store.eventTypes.register(ProductDescriptionUpdated::class)
            assertRegistrationMarker(null)

            completeReconnectPreflight.complete(Unit)
            connection.lifecycle.connections().first { it != originalConnectionId }
            store.eventTypes.register(ProductDescriptionUpdated::class)
            assertRegistrationMarker(null)
            assertEquals(2, checks.get())
        }
    }

    @Test
    fun `a refused registration is sent again automatically without markers on the next connection`() = runBlocking {
        serverVersion = "19.226.1"
        refuseMarkers = true
        EventStore(
            "products", "default", connection.services, connection.lifecycle,
            artifacts = KnownClientArtifacts(ProductDescriptionUpdated::class),
            autoDiscoverAndRegister = true
        )
        assertRegistrationMarker("?")

        serverVersion = "19.226.0"
        endFirstSession.complete(Unit)
        assertRegistrationMarker(null)
    }

    private suspend fun assertRegistrationMarker(marker: String?) {
        val registration = withTimeout(10_000) { registrations.receive() }
        val schemas = listOf(registration.schema, registration.generationsList.single().schema)
        for (schema in schemas) {
            val note = JsonParser.parseString(schema).asJsonObject.getAsJsonObject("properties").getAsJsonObject("note")
            assertEquals("string", note["type"].asString)
            assertEquals(marker, note["format"]?.asString)
        }
    }

    @Test
    fun `a new channel must obtain its own verdict`() = runBlocking {
        connection.services.eventSequences.append(Sequences.AppendRequest.getDefaultInstance())
        connection.close()
        compatible = false
        connection = createConnection()
        assertThrows(IllegalStateException::class.java) { connection.services }
        assertEquals(2, checks.get())
        assertEquals(1, writes.get())
    }
}
