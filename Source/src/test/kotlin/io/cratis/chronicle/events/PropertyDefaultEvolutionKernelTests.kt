// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventStores.Eventstores
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.connection.ChronicleConnection
import io.cratis.chronicle.connection.ChronicleConnectionString
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.json.chronicleGson
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

private const val DEFAULT_EVOLUTION_EVENT_ID = "CatalogProductUpdated"

/** Requires `CHRONICLE_INTEGRATION_CONNECTION_STRING`; skipped locally when it is absent. */
class PropertyDefaultEvolutionKernelTests {
    @EventType(id = DEFAULT_EVOLUTION_EVENT_ID, generation = 1)
    data class CatalogProductOriginallyUpdated(val name: String)

    @EventType(id = DEFAULT_EVOLUTION_EVENT_ID, generation = 1)
    data class CatalogProductUpdated(
        val name: String,
        @PropertyDefault("12.5") val price: Double,
        @PropertyDefault("\"NOK\"") val currency: String
    )

    @Test
    fun `an old event gains the recorded defaults after evolution and restart`() = runBlocking {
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
            val store = EventStore(storeName, "default", connection.services, connection.lifecycle)
            store.eventTypes.register(CatalogProductUpdated::class)

            val stored = store.eventLog.getFromSequenceNumber(EventSequenceNumber.first).single()
            assertEquals(1, stored.context.eventType.generation.value)
            assertEquals(
                CatalogProductUpdated("Notebook", 12.5, "NOK"),
                chronicleGson.fromJson(stored.content, CatalogProductUpdated::class.java)
            )
        }
    }
}
