// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventStores.Eventstores
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.connection.ChronicleConnection
import io.cratis.chronicle.connection.ChronicleConnectionString
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.json.chronicleGson
import io.cratis.chronicle.schemas.EventPropertyDefaults
import io.cratis.chronicle.schemas.JsonSchemaGenerator
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

private const val DEFAULT_EVOLUTION_EVENT_ID = "CatalogProductUpdated"

/** Requires `CHRONICLE_INTEGRATION_CONNECTION_STRING`; skipped locally when it is absent. */
class PropertyDefaultEvolutionKernelTests {
    @EventType(id = DEFAULT_EVOLUTION_EVENT_ID, generation = 1)
    data class CatalogProductOriginallyUpdated(val name: String)

    @EventType(id = DEFAULT_EVOLUTION_EVENT_ID, generation = 1)
    data class CatalogProductUpdated(
        val name: String,
        @PropertyDefault("12.5") val price: Double,
        @PropertyDefault("\"NOK\"") val currency: String,
        // Re-registration must also accept a decimal that is not exactly representable as a Double.
        @PropertyDefault("0.1") val discountRate: Double
    )

    @EventType(id = DEFAULT_EVOLUTION_EVENT_ID, generation = 1)
    private data class CatalogProductUpdatedWithoutProposals(
        val name: String,
        val price: Double,
        val currency: String = "USD",
        val discountRate: Double
    )

    @EventType(id = DEFAULT_EVOLUTION_EVENT_ID, generation = 1)
    private data class CatalogProductUpdatedWithConflictingCurrency(
        val name: String,
        val price: Double,
        @PropertyDefault("\"USD\"") val currency: String,
        val discountRate: Double
    )

    @Test
    fun `an old event gains the recorded defaults after evolution and keeps them after restart`() = runBlocking {
        val connectionString = System.getenv("CHRONICLE_INTEGRATION_CONNECTION_STRING")
        if (System.getenv("CI") != null) {
            assertTrue(connectionString != null, "CHRONICLE_INTEGRATION_CONNECTION_STRING must be set in CI")
        } else {
            assumeTrue(connectionString != null, "Set CHRONICLE_INTEGRATION_CONNECTION_STRING to run against a kernel")
        }
        val settings = ChronicleConnectionString.parse(connectionString!!)
        val storeName = "DefaultEvolution${UUID.randomUUID().toString().replace("-", "").take(12)}"
        ChronicleConnection(settings).use { connection ->
            connection.connect()
            val ensured = connection.services.eventStores.ensureEventStore(
                Eventstores.EnsureEventStoreRequest.newBuilder().setName(storeName).build()
            )
            assertTrue(ensured.isAuthorized)
            assertTrue(ensured.validationResultsList.isEmpty(), ensured.validationResultsList.toString())
            assertTrue(ensured.exceptionMessagesList.isEmpty(), ensured.exceptionMessagesList.toString())
            val store = EventStore(storeName, "default", connection.services, connection.lifecycle)

            store.eventTypes.register(CatalogProductOriginallyUpdated::class)
            val appended = store.eventLog.append("notebook", CatalogProductOriginallyUpdated("Notebook"))
            assertTrue(appended.isSuccess, appended.toString())
            store.eventTypes.register(CatalogProductUpdated::class)
        }

        ChronicleConnection(settings).use { connection ->
            connection.connect()
            val store = EventStore(
                storeName, "default", connection.services, connection.lifecycle,
                artifacts = KnownClientArtifacts(CatalogProductUpdatedWithoutProposals::class)
            )
            // Run the startup registration pass explicitly: awaitRegistration also returns after a failed pass.
            store.registerAll()
            assertRecordedCurrency(store)

            store.eventTypes.register(CatalogProductUpdated::class)
            assertThrows<ChronicleCommandRejected> {
                runBlocking { store.eventTypes.register(CatalogProductUpdatedWithConflictingCurrency::class) }
            }
            assertCurrencyConflict(connection, storeName)
            assertRecordedCurrency(store)

            val stored = store.eventLog.getFromSequenceNumber(EventSequenceNumber.first).single()
            assertEquals(1, stored.context.eventType.generation.value)
            assertEquals(
                CatalogProductUpdated("Notebook", 12.5, "NOK", 0.1),
                chronicleGson.fromJson(stored.content, CatalogProductUpdated::class.java)
            )
        }
    }

    private suspend fun assertRecordedCurrency(store: EventStore) {
        val generation = store.eventTypes.getAllGenerationsForEventType(DEFAULT_EVOLUTION_EVENT_ID).single()
        val currency = JsonParser.parseString(generation.schema).asJsonObject.getAsJsonObject("properties")
            .getAsJsonObject("currency")
        assertEquals(JsonPrimitive("NOK"), currency["default"])
    }

    private suspend fun assertCurrencyConflict(connection: ChronicleConnection, storeName: String) {
        // The registration envelope carries only prose. The read-only check gives the structured difference.
        val defaults = EventPropertyDefaults(DEFAULT_EVOLUTION_EVENT_ID)
        val schema = JsonSchemaGenerator.generateEventType(CatalogProductUpdatedWithConflictingCurrency::class, defaults)
        val request = Eventtypes.CheckEventTypeRegistrationsRequest.newBuilder()
            .setEventStore(storeName)
            .addTypes(
                Eventtypes.EventTypeRegistration.newBuilder()
                    .setType(Eventtypes.EventType.newBuilder().setId(DEFAULT_EVOLUTION_EVENT_ID).setGeneration(1))
                    .setSchema(schema)
                    .addGenerations(
                        Eventtypes.EventTypeGenerationDefinition.newBuilder()
                            .setGeneration(1)
                            .setSchema(schema)
                            .putAllPropertyDefaults(defaults.values)
                    )
            )
            .build()
        val envelope = connection.services.eventTypes.checkEventTypeRegistrations(request)
        assertTrue(envelope.isAuthorized)
        val result = envelope.response.resultsList.single()
        assertFalse(result.accepted)
        assertEquals("Breaking", result.classification)
        assertEquals("default", result.keyword)
        assertEquals("$/properties/currency", result.path)
    }
}
