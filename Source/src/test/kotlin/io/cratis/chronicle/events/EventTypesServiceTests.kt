// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import com.google.gson.Gson
import com.google.gson.JsonParser
import io.cratis.chronicle.eventSequences.ChronicleCommandRejected
import io.cratis.fundamentals.concepts.ConceptAs
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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

@EventType
private data class ProductUpdated(
    val name: String,
    val note: String?,
    val supplierId: UUID?,
    val email: NullableEmail?,
    val details: ProductDetails?,
    val tags: List<String?>?,
    val variants: List<ProductDetails?>,
    val detailsByMarket: Map<String, ProductDetails?>
)

class EventTypesServiceTests {

    @Test
    fun `registration marks nullable event properties without changing their types or marking list items`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterEventTypesRequest>()
        coEvery { stub.registerEventTypes(capture(request), any()) } returns
            Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

        EventTypesService("my-event-store", stub).register(ProductUpdated::class)

        val registration = request.captured.typesList.single()
        val properties = JsonParser.parseString(registration.schema).asJsonObject.getAsJsonObject("properties")
        assertEquals(JsonParser.parseString(registration.schema), JsonParser.parseString(registration.generationsList.single().schema))
        val expected = mapOf(
            "note" to ("string" to "?"),
            "supplierId" to ("string" to "guid?"),
            "email" to ("string" to "?"),
            "details" to ("object" to "?"),
            "tags" to ("array" to "?")
        )
        expected.forEach { (name, typeAndFormat) ->
            val property = properties.getAsJsonObject(name)
            assertEquals(typeAndFormat, property["type"].asString to property["format"]?.asString, name)
        }
        assertFalse(properties.getAsJsonObject("name").has("format"))

        val tag = properties.getAsJsonObject("tags").getAsJsonObject("items")
        assertEquals("string", tag["type"].asString)
        assertFalse(tag.has("format"))
        val variant = properties.getAsJsonObject("variants").getAsJsonObject("items")
        assertFalse(variant.has("format"))
        listOf(properties.getAsJsonObject("details"), variant).forEach { nested ->
            val label = nested.getAsJsonObject("properties").getAsJsonObject("label")
            assertEquals("string", label["type"].asString)
            assertEquals("?", label["format"].asString)
        }

        // Existing map schemas don't describe values, so their members cannot carry a marker.
        assertEquals(JsonParser.parseString("""{"type":"string"}"""), properties["detailsByMarket"])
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
