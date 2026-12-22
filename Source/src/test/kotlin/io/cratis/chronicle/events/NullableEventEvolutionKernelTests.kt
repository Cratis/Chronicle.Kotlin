// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventStores.Eventstores
import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.connection.ChronicleConnection
import io.cratis.chronicle.connection.ChronicleConnectionString
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.json.chronicleGson
import io.cratis.chronicle.schemas.JsonSchemaGenerator
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.util.UUID

private const val EVENT_ID = "NullableEvolutionProductUpdated"

/** Requires `CHRONICLE_INTEGRATION_CONNECTION_STRING`; skipped locally when it is absent. */
class NullableEventEvolutionKernelTests {
    @EventType(id = EVENT_ID, generation = 1)
    data class OriginalProductUpdated(val name: String, val note: String?, val quantity: Int?)

    @EventType(id = EVENT_ID, generation = 1)
    data class EvolvedProductUpdated(val name: String, val note: String?, val quantity: Int?, val label: String?)

    @Test
    fun `old and new clients can register the same generation and add nullable text without losing old events`() = runBlocking {
        val connectionString = System.getenv("CHRONICLE_INTEGRATION_CONNECTION_STRING")
        if (System.getenv("CI") != null) {
            assertTrue(connectionString != null, "CHRONICLE_INTEGRATION_CONNECTION_STRING must be set in CI")
        } else {
            assumeTrue(connectionString != null, "Set CHRONICLE_INTEGRATION_CONNECTION_STRING to run against a kernel")
        }
        val storeName = "NullableEvolution${UUID.randomUUID().toString().replace("-", "").take(12)}"
        ChronicleConnection(ChronicleConnectionString.parse(connectionString!!)).use { connection ->
            connection.connect()
            val ensured = connection.services.eventStores.ensureEventStore(
                Eventstores.EnsureEventStoreRequest.newBuilder().setName(storeName).build()
            )
            assertTrue(ensured.isAuthorized)
            assertTrue(ensured.validationResultsList.isEmpty(), ensured.validationResultsList.toString())
            assertTrue(ensured.exceptionMessagesList.isEmpty(), ensured.exceptionMessagesList.toString())
            val store = EventStore(storeName, "default", connection.services, connection.lifecycle)

            registerWithoutMarkers(storeName, connection.services.eventTypes)
            val original = OriginalProductUpdated("Notebook", "First edition", 3)
            val appended = store.eventLog.append("notebook", original)
            assertTrue(appended.isSuccess, appended.toString())

            store.eventTypes.register(OriginalProductUpdated::class)
            val withoutQuantity = OriginalProductUpdated("Lamp", null, null)
            val appendedWithoutQuantity = store.eventLog.append("lamp", withoutQuantity)
            assertTrue(appendedWithoutQuantity.isSuccess, appendedWithoutQuantity.toString())
            registerWithoutMarkers(storeName, connection.services.eventTypes)
            store.eventTypes.register(EvolvedProductUpdated::class)

            val stored = store.eventLog.getFromSequenceNumber(EventSequenceNumber.first)
            assertEquals(listOf(1, 1), stored.map { it.context.eventType.generation.value })
            assertEquals(
                listOf(original, withoutQuantity).map { EvolvedProductUpdated(it.name, it.note, it.quantity, null) },
                stored.map { chronicleGson.fromJson(it.content, EvolvedProductUpdated::class.java) }
            )
        }
    }

    private suspend fun registerWithoutMarkers(storeName: String, stub: EventTypesGrpcKt.EventTypesCoroutineStub) {
        // The general generator preserves the previous client's wire schema without event markers.
        val schema = JsonSchemaGenerator.generate(OriginalProductUpdated::class)
        val registration = Eventtypes.EventTypeRegistration.newBuilder()
            .setType(Eventtypes.EventType.newBuilder().setId(EVENT_ID).setGeneration(1))
            .setSchema(schema)
            .addGenerations(Eventtypes.EventTypeGenerationDefinition.newBuilder().setGeneration(1).setSchema(schema))
        val result = stub.registerEventTypes(
            Eventtypes.RegisterEventTypesRequest.newBuilder().setEventStore(storeName).addTypes(registration).build()
        )
        assertTrue(result.isAuthorized)
        assertTrue(result.validationResultsList.isEmpty(), result.validationResultsList.toString())
        assertTrue(result.exceptionMessagesList.isEmpty(), result.exceptionMessagesList.toString())
    }
}
