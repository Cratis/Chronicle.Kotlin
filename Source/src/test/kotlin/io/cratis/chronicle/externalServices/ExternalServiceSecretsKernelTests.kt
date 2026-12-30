// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.captures.CaptureDeclarationResult
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.eventually
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.kernelFacingHost
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.registerServicesThenArtifacts
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.requireKernel
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel
import io.cratis.chronicle.secrets.SecretStoreScope
import io.cratis.chronicle.sinks.ExternalServiceSink
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

/** Stored into an HTTP external service whose operations send a stored secret. */
@ReadModel
@ExternalServiceSink(service = "secret-orders", upsert = "PutOrder", read = "GetOrder", remove = "DeleteOrder")
@FromEvent(HttpSinkCustomerRegistered::class)
data class SecretOrder(val id: String = "", val name: String = "")

@EventType
data class PagedFeedItemObserved(val name: String)

/**
 * The write-only secret store, stored secrets in HTTP operations and paged capture sources against a real kernel that
 * has them (Chronicle 19.283.0 or later).
 */
class ExternalServiceSecretsKernelTests {
    private fun storeName() = "Secrets${UUID.randomUUID().toString().replace("-", "").take(12)}"

    @Test
    fun `a stored secret is listed by name only and removed`() = runBlocking {
        requireKernel()
        val client = ChronicleClient(ExternalServiceKernelSupport.options().withoutAutoRegistration())
        try {
            val store = client.getEventStore(storeName())
            store.registerAll()

            store.secrets.set("orders-api-key", "the-value-must-never-come-back")
            store.secrets.set("namespace-key", "another-value", SecretStoreScope.Namespace)

            val listed = store.secrets.list()
            val orders = listed.single { it.name == "orders-api-key" }
            assertEquals(SecretStoreScope.EventStore, orders.scope)
            assertEquals(SecretStoreScope.Namespace, listed.single { it.name == "namespace-key" }.scope)
            assertEquals(store.namespace, listed.single { it.name == "namespace-key" }.namespace)
            assertFalse(listed.toString().contains("the-value-must-never-come-back"))

            assertTrue(store.secrets.remove("orders-api-key"))
            assertFalse(store.secrets.remove("orders-api-key"))
            assertTrue(store.secrets.list().none { it.name == "orders-api-key" })
        } finally {
            client.dispose()
        }
    }

    private suspend fun registerSecretOrders(store: IEventStore, baseUrl: String) {
        store.secrets.set("orders-api-key", "key-from-the-store")
        store.secrets.set("customer-order-7-token", "token-of-order-7")
        store.externalServices.register("secret-orders") { builder ->
            builder
                .http(baseUrl)
                .allowWrites()
                .httpPutUpsert("PutOrder", "/orders/{key}") {
                    it.withSecretHeader("X-Api-Key", "orders-api-key")
                        .withSecretHeader("X-Customer-Token", "customer-{key}-token")
                        .withSecretValue("client_secret", "orders-api-key")
                }
                .httpDeleteRemove("DeleteOrder", "/orders/{key}") { it.withoutBody() }
                .httpGetRead("GetOrder", "/orders/{key}")
        }
    }

    @Test
    fun `an operation sends the stored secret in a header and in the body without it being in the registration`() = runBlocking {
        requireKernel()
        TestHttpService().use { service ->
            val client = ChronicleClient(ExternalServiceKernelSupport.options(HttpSinkCustomerRegistered::class, SecretOrder::class).withoutAutoRegistration())
            try {
                val store = registerServicesThenArtifacts(client, storeName()) { registerSecretOrders(it, "http://$kernelFacingHost:${service.port}") }
                store.eventLog.append("order-7", HttpSinkCustomerRegistered("Ada"))

                eventually { service.requestsOf("PUT").any { it.path == "/orders/order-7" } }
                val put = service.requestsOf("PUT").first { it.path == "/orders/order-7" }
                assertEquals("key-from-the-store", put.headers["x-api-key"])
                assertEquals("token-of-order-7", put.headers["x-customer-token"])
                assertTrue(put.body.contains("\"client_secret\":\"key-from-the-store\""), put.body)
            } finally {
                client.dispose()
            }
        }
    }

    @Test
    fun `registering a service that names a secret that is not stored is refused naming the secret`() = runBlocking {
        requireKernel()
        val client = ChronicleClient(ExternalServiceKernelSupport.options().withoutAutoRegistration())
        try {
            val store = client.getEventStore(storeName())
            val error = runCatching {
                store.externalServices.register("secret-orders") { builder ->
                    builder.http("http://example.invalid").allowWrites()
                        .httpPutUpsert("PutOrder", "/orders/{key}") { it.withSecretHeader("X-Api-Key", "never-stored") }
                        .httpGetRead("GetOrder", "/orders/{key}")
                }
            }.exceptionOrNull()

            assertTrue(error != null, "the kernel accepted a secret that is not stored")
            val message = generateSequence(error) { it.cause }.mapNotNull { it.message }.joinToString(" | ")
            assertTrue(message.contains("never-stored"), message)
        } finally {
            client.dispose()
        }
    }

    private fun declaration(extra: String) = """
        capture PagedFeed
          source api
            api FeedApi
            route /feed
            poll 1m
$extra
          key id
          append PagedFeedItemObserved
            when name
            name = ${'$'}.name
    """.trimIndent()

    @Test
    fun `the kernel accepts a capture with a response path and token paging`() = runBlocking {
        requireKernel()
        val client = ChronicleClient(ExternalServiceKernelSupport.options(PagedFeedItemObserved::class))
        try {
            val store = client.getEventStore(storeName())
            store.registerAll()
            store.externalServices.register("FeedApi") { it.http("http://example.invalid") }

            val result = store.captures.register(
                UUID.randomUUID().toString(),
                declaration("            response data.items\n            paging token meta.cursor as after\n            pages 5")
            )
            assertTrue(result is CaptureDeclarationResult.Accepted, result.toString())
        } finally {
            client.dispose()
        }
    }

    @Test
    fun `the kernel rejects a page limit without paging`() = runBlocking {
        requireKernel()
        val client = ChronicleClient(ExternalServiceKernelSupport.options(PagedFeedItemObserved::class))
        try {
            val store = client.getEventStore(storeName())
            store.registerAll()
            store.externalServices.register("FeedApi") { it.http("http://example.invalid") }

            val result = store.captures.register(UUID.randomUUID().toString(), declaration("            pages 5"))
            assertTrue(result is CaptureDeclarationResult.Rejected, result.toString())
        } finally {
            client.dispose()
        }
    }
}
