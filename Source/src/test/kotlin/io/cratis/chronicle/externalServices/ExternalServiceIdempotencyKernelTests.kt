// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.eventually
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.kernelFacingHost
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.observersOf
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.registerServicesThenArtifacts
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.requireKernel
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel
import io.cratis.chronicle.sinks.ExternalServiceReplay
import io.cratis.chronicle.sinks.ExternalServiceSink
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

/** Replay not stated, over a POST upsert the verb makes not idempotent: the observer is not replayable. */
@ReadModel
@ExternalServiceSink(service = "orders", upsert = "PostOrder", read = "GetOrder")
@FromEvent(HttpSinkCustomerRegistered::class)
data class IdemDerivedPostOrder(val id: String = "", val name: String = "")

/** Replay not stated, over a POST upsert declared idempotent: replayable. */
@ReadModel
@ExternalServiceSink(service = "orders", upsert = "PostOrderIdempotent", read = "GetOrder")
@FromEvent(HttpSinkCustomerRegistered::class)
data class IdemDerivedIdempotentOrder(val id: String = "", val name: String = "")

/** Replay stated allowed over an upsert declared idempotent: accepted and replayable. */
@ReadModel
@ExternalServiceSink(service = "orders", upsert = "PostOrderIdempotent", read = "GetOrder", replay = ExternalServiceReplay.Allowed)
@FromEvent(HttpSinkCustomerRegistered::class)
data class IdemAllowedIdempotentOrder(val id: String = "", val name: String = "")

/** Replay stated none over a POST upsert: accepted, not replayable. */
@ReadModel
@ExternalServiceSink(service = "orders", upsert = "PostOrder", read = "GetOrder", replay = ExternalServiceReplay.Disallowed)
@FromEvent(HttpSinkCustomerRegistered::class)
data class IdemNoneOrder(val id: String = "", val name: String = "")

/** Replay stated allowed over a POST upsert that is not idempotent by its verb: refused. */
@ReadModel
@ExternalServiceSink(service = "orders", upsert = "PostOrder", read = "GetOrder", replay = ExternalServiceReplay.Allowed)
@FromEvent(HttpSinkCustomerRegistered::class)
data class IdemAllowedPostOrder(val id: String = "", val name: String = "")

/** Replay stated allowed over a PUT declared not idempotent: refused. */
@ReadModel
@ExternalServiceSink(service = "orders", upsert = "PutOrderAppends", read = "GetOrder", replay = ExternalServiceReplay.Allowed)
@FromEvent(HttpSinkCustomerRegistered::class)
data class IdemAllowedAppendingOrder(val id: String = "", val name: String = "")

/** Replay stated allowed over a gRPC write that states nothing: refused. */
@ReadModel
@ExternalServiceSink(service = "accounts-grpc-unstated", upsert = "PutAccount", read = "GetAccount", replay = ExternalServiceReplay.Allowed)
@FromEvent(GrpcSinkAccountOpened::class)
data class IdemAllowedUnstatedGrpcAccount(val id: String = "", val name: String = "")

/**
 * Per-operation idempotency against a real kernel that has it (19.282.0 or later): what the kernel derives for a sink
 * that states no replay, and what it refuses when replay is stated allowed over a write that is not idempotent.
 */
class ExternalServiceIdempotencyKernelTests {
    private fun storeName() = "Idem${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private suspend fun registerOrders(store: IEventStore, baseUrl: String) {
        store.externalServices.register("orders") { builder ->
            builder
                .http(baseUrl)
                .allowWrites()
                .httpPostUpsert("PostOrder", "/orders/{key}")
                .httpPostUpsert("PostOrderIdempotent", "/orders/{key}") { it.idempotent() }
                .httpPutUpsert("PutOrderAppends", "/orders/{key}") { it.notIdempotent() }
                .httpGetRead("GetOrder", "/orders/{key}")
        }
    }

    /** The kernel's refusal, wherever in the failure chain the client puts it. */
    private fun refusalOf(error: Throwable?): String =
        generateSequence(error) { it.cause }.mapNotNull { it.message }.joinToString(" | ")

    @Test
    fun `a sink that states no replay is derived from the operations, replayable only when every write is idempotent`() = runBlocking {
        requireKernel()
        TestHttpService().use { service ->
            val client = ChronicleClient(
                ExternalServiceKernelSupport.options(
                    HttpSinkCustomerRegistered::class,
                    IdemDerivedPostOrder::class, IdemDerivedIdempotentOrder::class, IdemAllowedIdempotentOrder::class, IdemNoneOrder::class,
                ).withoutAutoRegistration()
            )
            try {
                val name = storeName()
                registerServicesThenArtifacts(client, name) { registerOrders(it, "http://$kernelFacingHost:${service.port}") }

                val expected = listOf("IdemDerivedPostOrder", "IdemDerivedIdempotentOrder", "IdemAllowedIdempotentOrder", "IdemNoneOrder")
                var observers = observersOf(name)
                eventually {
                    observers = observersOf(name)
                    expected.all { model -> observers.any { it.id.contains(model) } }
                }
                fun replayable(model: String) = observers.single { it.id.contains(model) }.isReplayable

                assertFalse(replayable("IdemDerivedPostOrder"), "derived over a POST that is not idempotent")
                assertTrue(replayable("IdemDerivedIdempotentOrder"), "derived over a POST declared idempotent")
                assertTrue(replayable("IdemAllowedIdempotentOrder"), "allowed over an operation declared idempotent")
                assertFalse(replayable("IdemNoneOrder"), "none is never replayable")
            } finally {
                client.dispose()
            }
        }
    }

    @Test
    fun `an upsert declared idempotent is sent with its idempotency key`() = runBlocking {
        requireKernel()
        TestHttpService().use { service ->
            val client = ChronicleClient(
                ExternalServiceKernelSupport.options(HttpSinkCustomerRegistered::class, IdemDerivedIdempotentOrder::class).withoutAutoRegistration()
            )
            try {
                val store = registerServicesThenArtifacts(client, storeName()) { registerOrders(it, "http://$kernelFacingHost:${service.port}") }
                store.eventLog.append("order-1", HttpSinkCustomerRegistered("Ada"))

                eventually { service.requestsOf("POST").any { it.path == "/orders/order-1" } }
                val post = service.requestsOf("POST").first { it.path == "/orders/order-1" }
                assertTrue(post.headers["idempotency-key"]?.isNotBlank() == true, post.headers.toString())
            } finally {
                client.dispose()
            }
        }
    }

    @Test
    fun `replay stated allowed over a write that is not idempotent is refused with the operation named`() = runBlocking {
        requireKernel()
        TestHttpService().use { service ->
            val client = ChronicleClient(ExternalServiceKernelSupport.options(HttpSinkCustomerRegistered::class).withoutAutoRegistration())
            try {
                val store = registerServicesThenArtifacts(client, storeName()) { registerOrders(it, "http://$kernelFacingHost:${service.port}") }

                val byVerb = runCatching { store.readModels.register(IdemAllowedPostOrder::class) }.exceptionOrNull()
                val byDeclaration = runCatching { store.readModels.register(IdemAllowedAppendingOrder::class) }.exceptionOrNull()

                assertTrue(byVerb != null, "the kernel accepted replay over a POST that is not idempotent")
                val byVerbMessage = refusalOf(byVerb)
                assertTrue(byVerbMessage.contains("PostOrder") && byVerbMessage.contains("not idempotent"), byVerbMessage)
                assertTrue(byDeclaration != null, "the kernel accepted replay over an operation declared not idempotent")
                val byDeclarationMessage = refusalOf(byDeclaration)
                assertTrue(byDeclarationMessage.contains("PutOrderAppends") && byDeclarationMessage.contains("declared not idempotent"), byDeclarationMessage)
            } finally {
                client.dispose()
            }
        }
    }

    @Test
    fun `replay stated allowed over a gRPC write that states nothing is refused`() = runBlocking {
        requireKernel()
        TestGrpcService().use { service ->
            val client = ChronicleClient(ExternalServiceKernelSupport.options(GrpcSinkAccountOpened::class).withoutAutoRegistration())
            try {
                val store = registerServicesThenArtifacts(client, storeName()) {
                    it.externalServices.register("accounts-grpc-unstated") { builder ->
                        @Suppress("DEPRECATION")
                        builder
                            .grpc("http://$kernelFacingHost:${service.port}")
                            .withGrpcDescriptorSet(service.descriptorSet)
                            .allowWrites()
                            .grpcUpsert("PutAccount", "accounts.Accounts/Put", keyField = "id", bodyField = "account")
                            .grpcRead("GetAccount", "accounts.Accounts/Get", keyField = "id")
                    }
                }

                val error = runCatching { store.readModels.register(IdemAllowedUnstatedGrpcAccount::class) }.exceptionOrNull()

                assertTrue(error != null, "the kernel accepted replay over a gRPC write that states no idempotency")
                val message = refusalOf(error)
                assertTrue(message.contains("PutAccount") && message.contains("no idempotency stated"), message)
            } finally {
                client.dispose()
            }
        }
    }
}
