// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import com.google.gson.Gson
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.cratis.fundamentals.concepts.ConceptAs
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@EventType
private data class ProductRegistered(val name: String, val price: Double)

private data class NullableEmail(val address: String) : ConceptAs<String> {
    override fun value(): String = address
}

private data class ProductDetails(val label: String?)

private enum class ProductStatus { DRAFT, ACTIVE }

@EventType
private data class ProductUpdated(
    val available: Boolean?,
    val availableOn: LocalDate?,
    val name: String,
    val note: String?,
    val price: Double?,
    val quantity: Int?,
    val status: ProductStatus?,
    val supplierId: UUID?,
    val email: NullableEmail?,
    val details: ProductDetails?,
    val tags: List<String?>?,
    val variants: List<ProductDetails?>,
    val detailsByMarket: Map<String, ProductDetails?>
)

class EventTypesServiceTests {

    @Test
    fun `registration marks only unformatted nullable text lists and objects`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterEventTypesRequest>()
        coEvery { stub.registerEventTypes(capture(request), any()) } returns
            Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

        EventTypesService("my-event-store", stub) { "19.226.1" }.register(ProductUpdated::class)

        val registration = request.captured.typesList.single()
        val expected = """{"type":"object","properties":{
            |"available":{"type":"boolean"},
            |"availableOn":{"type":"string","format":"date"},
            |"details":{"type":"object","properties":{"label":{"type":"string","format":"?"}},"format":"?"},
            |"detailsByMarket":{"type":"string"},
            |"email":{"type":"string","format":"?"},
            |"name":{"type":"string"},
            |"note":{"type":"string","format":"?"},
            |"price":{"type":"number","format":"double"},
            |"quantity":{"type":"integer","format":"int32"},
            |"status":{"type":"integer","enum":[0,1],"x-enumNames":["DRAFT","ACTIVE"]},
            |"supplierId":{"type":"string","format":"guid"},
            |"tags":{"type":"array","items":{"type":"string"},"format":"?"},
            |"variants":{"type":"array","items":{"type":"object","properties":{"label":{"type":"string","format":"?"}}}}}}
        """.trimMargin().replace("\n", "")
        assertEquals(expected, registration.schema)
        assertEquals(expected, registration.generationsList.single().schema)
    }

    @Test
    fun `register sends a real schema reflecting the event class's properties, not an empty object`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterEventTypesRequest>()
        coEvery { stub.registerEventTypes(capture(request), any()) } returns
            Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

        val service = EventTypesService("my-event-store", stub)
        service.register(ProductRegistered::class)

        val schema = request.captured.typesList.single().schema
        assertNotEquals("{}", schema)

        @Suppress("UNCHECKED_CAST")
        val parsed = Gson().fromJson(schema, Map::class.java) as Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val properties = parsed["properties"] as Map<String, Any?>
        assertTrue(properties.containsKey("name"))
        assertTrue(properties.containsKey("price"))
        assertEquals("string", (properties["name"] as Map<*, *>)["type"])
        assertEquals("number", (properties["price"] as Map<*, *>)["type"])
    }

    @Test
    fun `register throws when the kernel reports the registration failed`() = runBlocking {
        // Reproduces #86 - the kernel's CommandResult was discarded, so a rejected registration
        // looked identical to a successful one and the event type was silently never stored.
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        coEvery { stub.registerEventTypes(any(), any()) } returns
            Eventtypes.CommandResult.newBuilder()
                .setIsAuthorized(true)
                .addExceptionMessages("Event type 'ProductRegistered' with generation '1' is missing from the event store")
                .build()

        val service = EventTypesService("my-event-store", stub)
        assertThrows(ChronicleCommandRejected::class.java) {
            runBlocking { service.register(ProductRegistered::class) }
        }
    }

    @Test
    fun `register throws when the kernel reports the caller is not authorized`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        coEvery { stub.registerEventTypes(any(), any()) } returns
            Eventtypes.CommandResult.newBuilder()
                .setIsAuthorized(false)
                .setAuthorizationFailureReason("not allowed")
                .build()

        val service = EventTypesService("my-event-store", stub)
        assertThrows(ChronicleCommandRejected::class.java) {
            runBlocking { service.register(ProductRegistered::class) }
        }
    }

    @Test
    fun `registerSingle throws when the kernel reports the registration failed`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        coEvery { stub.registerSingleEventType(any(), any()) } returns
            Eventtypes.CommandResult.newBuilder()
                .setIsAuthorized(true)
                .addExceptionMessages("rejected")
                .build()

        val service = EventTypesService("my-event-store", stub)
        assertThrows(ChronicleCommandRejected::class.java) {
            runBlocking { service.registerSingle(ProductRegistered::class) }
        }
    }

    @Test
    fun `getRegisteredEventTypes is empty before anything has been registered`() {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val service = EventTypesService("my-event-store", stub)

        assertTrue(service.getRegisteredEventTypes().isEmpty())
    }

    @Test
    fun `getRegisteredEventTypes reflects every class registered through register`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        coEvery { stub.registerEventTypes(any(), any()) } returns
            Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

        val service = EventTypesService("my-event-store", stub)
        service.register(ProductRegistered::class)

        val registered = service.getRegisteredEventTypes()
        assertEquals(1, registered.size)
        assertEquals("ProductRegistered", registered.single().id.value)
    }

    @Test
    fun `getRegisteredEventTypes reflects a class registered through registerSingle`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        coEvery { stub.registerSingleEventType(any(), any()) } returns
            Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

        val service = EventTypesService("my-event-store", stub)
        service.registerSingle(ProductRegistered::class)

        assertEquals(1, service.getRegisteredEventTypes().size)
    }
}
