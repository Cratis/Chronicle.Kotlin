// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.externalServices

import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.eventually
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.kernelFacingHost
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.observersOf
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.registerServicesThenArtifacts
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.requireKernel
import io.cratis.chronicle.externalServices.ExternalServiceKernelSupport.staysTrue
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.readModels.ReadModel
import io.cratis.chronicle.sinks.ExternalServiceReplay
import io.cratis.chronicle.sinks.ExternalServiceSink
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

@EventType
data class HttpSinkCustomerRegistered(val name: String)

@EventType
data class HttpSinkCustomerRenamed(val name: String)

@EventType
data class HttpSinkCustomerRemoved(val reason: String = "")

/** Projected into the external service; the id of the instance is the event source id. */
@ReadModel
@ExternalServiceSink(service = "projected-customers", upsert = "PutCustomer", read = "GetCustomer", remove = "DeleteCustomer")
@FromEvent(HttpSinkCustomerRegistered::class)
@FromEvent(HttpSinkCustomerRenamed::class)
@RemovedWith(HttpSinkCustomerRemoved::class)
data class HttpSinkProjectedCustomer(val id: String = "", val name: String = "")

/** Projected into a service whose replay is disallowed. */
@ReadModel
@ExternalServiceSink(service = "projected-customers", upsert = "PutCustomer", read = "GetCustomer", replay = ExternalServiceReplay.Disallowed)
@FromEvent(HttpSinkCustomerRegistered::class)
data class HttpSinkNoReplayCustomer(val id: String = "", val name: String = "")

/** Reduced into the external service. */
@ReadModel
@ExternalServiceSink(service = "reduced-customers", upsert = "PutCustomer", read = "GetCustomer")
data class HttpSinkReducedCustomer(val id: String = "", val name: String = "")

@Reducer("http-sink-reduced-customers")
class HttpSinkCustomerReducer {
    fun registered(event: HttpSinkCustomerRegistered, current: HttpSinkReducedCustomer?): HttpSinkReducedCustomer =
        HttpSinkReducedCustomer(current?.id ?: "", event.name)

    fun renamed(event: HttpSinkCustomerRenamed, current: HttpSinkReducedCustomer?): HttpSinkReducedCustomer =
        HttpSinkReducedCustomer(current?.id ?: "", event.name)
}

/** External service sinks over HTTP on a real kernel, with this test acting as the external service. */
class HttpExternalServiceSinkKernelTests {
    private fun storeName() = "HttpSink${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private suspend fun registerService(store: io.cratis.chronicle.IEventStore, name: String, baseUrl: String) {
        store.externalServices.register(name) { builder ->
            builder
                .http(baseUrl)
                .allowWrites()
                .httpUpsert("PutCustomer", "PUT", "/customers/{key}")
                .httpRemove("DeleteCustomer", "DELETE", "/customers/{key}") { it.withoutBody() }
                .httpRead("GetCustomer", "GET", "/customers/{key}")
        }
    }

    @Test
    fun `a projection stored in an external service writes upserts and removals and reads the state back`() = runBlocking {
        requireKernel()
        TestHttpService().use { service ->
            val client = ChronicleClient(
                ExternalServiceKernelSupport.options(
                    HttpSinkCustomerRegistered::class, HttpSinkCustomerRenamed::class, HttpSinkCustomerRemoved::class,
                    HttpSinkProjectedCustomer::class,
                ).withoutAutoRegistration()
            )
            try {
                val storeName = storeName()
                val store = registerServicesThenArtifacts(client, storeName) {
                    registerService(it, "projected-customers", "http://$kernelFacingHost:${service.port}")
                }
                val id = "customer-1"
                store.eventLog.append(id, HttpSinkCustomerRegistered("Ada"))

                eventually { service.requestsOf("PUT").any { it.path == "/customers/$id" } }
                val upsert = service.requestsOf("PUT").first { it.path == "/customers/$id" }
                assertTrue(upsert.body.contains("Ada"), upsert.body)
                assertTrue(upsert.headers["idempotency-key"]?.isNotBlank() == true, upsert.headers.toString())
                assertTrue(upsert.headers["x-correlation-id"]?.isNotBlank() == true, upsert.headers.toString())
                // The previous state is read back from the service before it is written.
                assertTrue(service.requestsOf("GET").any { it.path == "/customers/$id" })

                // Renaming to what the service already holds changes nothing, so nothing is written.
                val puts = service.requestsOf("PUT").size
                store.eventLog.append(id, HttpSinkCustomerRenamed("Ada"))
                staysTrue { service.requestsOf("PUT").size == puts }
                assertEquals(puts, service.requestsOf("PUT").size)

                store.eventLog.append(id, HttpSinkCustomerRenamed("Grace"))
                eventually { service.requestsOf("PUT").size == puts + 1 }
                assertTrue(service.requestsOf("PUT").last().body.contains("Grace"))

                store.eventLog.append(id, HttpSinkCustomerRemoved())
                eventually { service.requestsOf("DELETE").any { it.path == "/customers/$id" } }
                val removal = service.requestsOf("DELETE").first { it.path == "/customers/$id" }
                assertTrue(removal.headers["idempotency-key"]?.isNotBlank() == true, removal.headers.toString())
                assertTrue(removal.headers["x-correlation-id"]?.isNotBlank() == true, removal.headers.toString())
            } finally {
                client.dispose()
            }
        }
    }

    @Test
    fun `a reducer stored in an external service writes its state`() = runBlocking {
        requireKernel()
        TestHttpService().use { service ->
            val client = ChronicleClient(
                ExternalServiceKernelSupport.options(
                    HttpSinkCustomerRegistered::class, HttpSinkCustomerRenamed::class,
                    HttpSinkReducedCustomer::class, HttpSinkCustomerReducer::class,
                ).withoutAutoRegistration()
            )
            try {
                val store = registerServicesThenArtifacts(client, storeName()) {
                    registerService(it, "reduced-customers", "http://$kernelFacingHost:${service.port}")
                }
                val id = "customer-2"
                store.eventLog.append(id, HttpSinkCustomerRegistered("Ada"))
                eventually { service.requestsOf("PUT").any { it.path == "/customers/$id" } }
                val upsert = service.requestsOf("PUT").first { it.path == "/customers/$id" }
                assertTrue(upsert.body.contains("Ada"), upsert.body)
                assertTrue(upsert.headers["idempotency-key"]?.isNotBlank() == true)
                assertTrue(upsert.headers["x-correlation-id"]?.isNotBlank() == true)
            } finally {
                client.dispose()
            }
        }
    }

    @Test
    fun `disallowing replay makes the observer non replayable`() = runBlocking {
        requireKernel()
        TestHttpService().use { service ->
            val client = ChronicleClient(
                ExternalServiceKernelSupport.options(
                    HttpSinkCustomerRegistered::class, HttpSinkCustomerRenamed::class, HttpSinkCustomerRemoved::class,
                    HttpSinkProjectedCustomer::class, HttpSinkNoReplayCustomer::class,
                ).withoutAutoRegistration()
            )
            try {
                val storeName = storeName()
                registerServicesThenArtifacts(client, storeName) {
                    registerService(it, "projected-customers", "http://$kernelFacingHost:${service.port}")
                }
                var observers = observersOf(storeName)
                eventually {
                    observers = observersOf(storeName)
                    listOf("HttpSinkNoReplayCustomer", "HttpSinkProjectedCustomer").all { model -> observers.any { it.id.contains(model) } }
                }
                val noReplay = observers.single { it.id.contains("HttpSinkNoReplayCustomer") }
                val replayable = observers.single { it.id.contains("HttpSinkProjectedCustomer") }
                assertFalse(noReplay.isReplayable)
                assertTrue(replayable.isReplayable)
            } finally {
                client.dispose()
            }
        }
    }
}
