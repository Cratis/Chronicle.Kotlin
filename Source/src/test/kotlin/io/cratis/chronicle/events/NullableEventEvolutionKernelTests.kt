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
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import java.util.UUID

private const val CONNECTION = "CHRONICLE_INTEROP_CONNECTION"
private const val EVENT_ID = "NullableEvolutionProductUpdated"

/** Opt in with a released Chronicle kernel (19.268.0 or later). */
@EnabledIfEnvironmentVariable(named = CONNECTION, matches = ".+")
class NullableEventEvolutionKernelTests {
    @EventType(id = EVENT_ID, generation = 1)
    data class OriginalProductUpdated(val name: String, val note: String?)

    @EventType(id = EVENT_ID, generation = 1)
    data class EvolvedProductUpdated(val name: String, val note: String?, val label: String?)

    @Test
    fun `old and new clients can register the same generation and add nullable text without losing old events`() = runBlocking {
        val storeName = "NullableEvolution${UUID.randomUUID().toString().replace("-", "").take(12)}"
        ChronicleConnection(ChronicleConnectionString.parse(System.getenv(CONNECTION))).use { connection ->
            connection.connect()
            val ensured = connection.services.eventStores.ensureEventStore(
                Eventstores.EnsureEventStoreRequest.newBuilder().setName(storeName).build()
            )
            assertTrue(ensured.isAuthorized)
            assertTrue(ensured.validationResultsList.isEmpty(), ensured.validationResultsList.toString())
            assertTrue(ensured.exceptionMessagesList.isEmpty(), ensured.exceptionMessagesList.toString())
            val store = EventStore(storeName, "default", connection.services, connection.lifecycle)

            registerWithoutMarkers(storeName, connection.services.eventTypes)
            val original = OriginalProductUpdated("Notebook", "First edition")
            val appended = store.eventLog.append("notebook", original)
            assertTrue(appended.isSuccess, appended.toString())

            store.eventTypes.register(OriginalProductUpdated::class)
            registerWithoutMarkers(storeName, connection.services.eventTypes)
            store.eventTypes.register(EvolvedProductUpdated::class)

            val stored = store.eventLog.getFromSequenceNumber(EventSequenceNumber.first).single()
            assertEquals(1, stored.context.eventType.generation.value)
            assertEquals(
                EvolvedProductUpdated(original.name, original.note, null),
                chronicleGson.fromJson(stored.content, EvolvedProductUpdated::class.java)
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
