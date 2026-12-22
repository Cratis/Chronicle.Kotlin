// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.ChronicleOptions
import io.cratis.chronicle.artifacts.KnownClientArtifacts
import io.cratis.chronicle.connection.ChronicleConnectionString
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class PinnedGenerationDeliveryKernelTests {
    @EventType(id = "GenerationDeliveryItemNamed", generation = 1)
    data class ItemNamedV1(val name: String)

    @EventType(id = "GenerationDeliveryItemNamed", generation = 2)
    data class ItemNamedV2(val title: String)

    class ItemNameMigration : EventTypeMigration<ItemNamedV2, ItemNamedV1>(ItemNamedV2::class, ItemNamedV1::class) {
        override fun upcast(builder: EventTypeMigrationBuilder<ItemNamedV2, ItemNamedV1>) {
            builder.renamedFrom(ItemNamedV2::title, ItemNamedV1::name)
        }

        override fun downcast(builder: EventTypeMigrationBuilder<ItemNamedV1, ItemNamedV2>) {
            builder.renamedFrom(ItemNamedV1::name, ItemNamedV2::title)
        }
    }

    @Reactor
    @GenerationDelivery(EventGenerationDelivery.Pinned)
    class OlderReactor(private val received: CompletableDeferred<Pair<ItemNamedV1, EventContext>>) {
        fun itemNamed(event: ItemNamedV1, context: EventContext) {
            received.complete(event to context)
        }
    }

    @Test
    fun `a pinned older reactor receives its own event shape and the original append generation`() = runBlocking {
        val connectionString = System.getenv("CHRONICLE_INTEGRATION_CONNECTION_STRING")
        if (System.getenv("CI") != null) {
            assertTrue(connectionString != null, "CHRONICLE_INTEGRATION_CONNECTION_STRING must be set in CI")
        } else {
            assumeTrue(connectionString != null, "Set CHRONICLE_INTEGRATION_CONNECTION_STRING to run against a kernel")
        }

        val storeName = "PinnedGeneration${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val options = ChronicleOptions(
            ChronicleConnectionString.parse(connectionString!!),
            artifacts = KnownClientArtifacts(ItemNamedV1::class, ItemNamedV2::class, ItemNameMigration::class)
        )
        val client = ChronicleClient(options)
        try {
            val store = client.getEventStore(storeName)
            store.awaitRegistration()

            val result = store.eventLog.append("item-1", ItemNamedV2("The Kernel"))
            assertTrue(result.isSuccess, result.errors.toString())

            // A new observer catches up from the beginning, so this doesn't rely on subscription timing.
            val received = CompletableDeferred<Pair<ItemNamedV1, EventContext>>()
            val job = store.reactors.register(OlderReactor(received))
            try {
                val (event, context) = withTimeout(30_000) { received.await() }
                assertEquals(ItemNamedV1("The Kernel"), event)
                assertEquals(1, context.eventType.generation.value)
                assertEquals(2, context.appendedGeneration?.value)
            } finally {
                job.cancelAndJoin()
            }
        } finally {
            client.dispose()
        }
    }
}
