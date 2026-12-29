// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.Clients.Clients
import Cratis.Chronicle.Contracts.EventStores.Eventstores
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import Cratis.Chronicle.Contracts.Sequences.Sequences
import com.google.gson.JsonParser
import com.google.protobuf.ByteString
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.compliance.ComplianceService
import io.cratis.chronicle.compliance.Pii
import io.cratis.chronicle.confidentiality.Encrypted
import io.cratis.chronicle.connection.ChronicleConnection
import io.cratis.chronicle.connection.ChronicleConnectionString
import io.cratis.chronicle.constraints.Constraint
import io.cratis.chronicle.constraints.IConstraint
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.eventSequences.EventSequenceId
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.ensureSuccess
import io.cratis.chronicle.json.chronicleGson
import io.cratis.chronicle.schemas.JsonSchemaGenerator
import io.cratis.chronicle.toBclGuid
import java.util.UUID
import kotlin.reflect.KClass
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

private const val EVENT_ID = "ProductListingRevised"
private const val RECIPIENT_EVENT_ID = "RecipientRegistered"
private const val PRODUCT_REFERENCE_SCHEMA = """{"type":"object","properties":{"name":{"type":"string"}}}"""
private const val PREVIOUS_SCHEMA = """{"type":"object","properties":{"details":{"type":"object","properties":{"label":{"type":"string"}}},"featured":{"type":"boolean"},"name":{"type":"string"},"note":{"type":"string"},"quantity":{"type":"integer","format":"int32"},"tags":{"type":"array","items":{"type":"string"}}}}"""

/** The CI kernel lane runs these tests; a local run without a connection skips them. */
class NullableEventEvolutionKernelTests {
    data class ProductDetails(val label: String)

    @EventType(id = EVENT_ID)
    data class ProductListingRevised(
        val name: String,
        val note: String?,
        val tags: List<String>?,
        val details: ProductDetails?,
        val quantity: Int?,
        val featured: Boolean?
    )

    @EventType(id = RECIPIENT_EVENT_ID)
    data class RecipientRegistered(
        val city: String?,
        @Pii val fullName: String?,
        @Pii val nicknames: List<String>?,
        @Encrypted val doorCode: String?
    )

    enum class Property(val key: String, val storedDefault: String?) {
        TEXT("note", null),
        LIST("tags", null),
        OBJECT("details", null),
        NUMBER("quantity", "0"),
        BOOLEAN("featured", "false")
    }

    @Constraint
    private class UniqueProductListingValue(private val property: Property) : IConstraint {
        override fun define(builder: IConstraintBuilder) {
            builder.perEventStreamId().unique { it.onWithPropertyName(ProductListingRevised::class, property.key) }
        }
    }

    @ParameterizedTest
    @EnumSource(Property::class)
    fun `omission is unchanged and only marked properties accept explicit null after upgrade and rollback`(property: Property) = runBlocking {
        withStore { connection, store, name ->
            registerPrevious(connection, name, PREVIOUS_SCHEMA)
            store.constraints.register(UniqueProductListingValue(property))
            if (property == Property.TEXT) {
                val text = """{"name":"Notebook","note":"Reserved"}"""
                assertTrue(append(connection, name, "control-a", "control", text).accepted())
                val duplicate = append(connection, name, "control-b", "control", text)
                assertTrue(duplicate.errorsList.isEmpty(), duplicate.toString())
                assertEquals(listOf("UniqueProductListingValue"), duplicate.constraintNames())
            }
            val keepsExplicitNull = keepsExplicitNull(connection)

            val baseline = appendAndRead(connection, store, name, property, "before", acceptsNull = false, keepsExplicitNull)
            registerMarked(connection, name)
            val acceptsNull = property.storedDefault == null
            assertEquals(baseline, appendAndRead(connection, store, name, property, "upgraded", acceptsNull, keepsExplicitNull))
            registerPrevious(connection, name, PREVIOUS_SCHEMA)
            assertEquals(baseline, appendAndRead(connection, store, name, property, "rollback", acceptsNull, keepsExplicitNull))
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `registrations in either marker order keep the same generation and retain the marker once stored`(markedFirst: Boolean) = runBlocking {
        withStore { connection, store, name ->
            for ((index, marked) in listOf(markedFirst, !markedFirst).withIndex()) {
                if (marked) registerMarked(connection, name)
                else registerPrevious(connection, name, PREVIOUS_SCHEMA)

                val generations = store.eventTypes.getAllGenerationsForEventType(EVENT_ID)
                assertEquals(listOf(1), generations.map { it.type.generation })
                val schema = JsonParser.parseString(generations.single().schema).asJsonObject
                val properties = schema.getAsJsonObject("properties")
                val storedMarker = if (markedFirst || index == 1) "?" else null
                for (key in listOf("note", "tags", "details")) {
                    assertEquals(storedMarker, properties.getAsJsonObject(key)["format"]?.asString, schema.toString())
                }
            }
        }
    }

    @Test
    fun `adding marked properties in place leaves the original generation readable`() = runBlocking {
        withStore { connection, store, name ->
            registerPrevious(connection, name, PRODUCT_REFERENCE_SCHEMA)
            assertTrue(append(connection, name, "older", "older", """{"name":"Notebook"}""").accepted())

            registerMarked(connection, name)
            val updated = ProductListingRevised("Lamp", "Last one", listOf("lighting"), ProductDetails("Oak"), 4, true)
            assertTrue(store.eventLog.append("newer", updated).isSuccess)

            val events = store.eventLog.getFromSequenceNumber(EventSequenceNumber.first)
            assertEquals(listOf(1, 1), events.map { it.context.eventType.generation.value })
            assertEquals("Notebook", readProductListing(events.first().content).name)
            val older = JsonParser.parseString(events.first().content).asJsonObject
            for (property in listOf(Property.TEXT, Property.LIST, Property.OBJECT)) {
                assertTrue(!older.has(property.key), older.toString())
            }
            assertEquals(updated, readProductListing(events.last().content))
        }
    }

    @Test
    fun `protected values stay protected when their properties become nullable`() = runBlocking {
        withStore { connection, store, name ->
            val unmarked = JsonSchemaGenerator.generateEventType(RecipientRegistered::class, markNullable = false)
            assertTrue(!unmarked.contains("\"?\""), unmarked)
            val readable = JsonParser.parseString(
                """{"city":"Oslo","fullName":"Ada Berg","nicknames":["Addie"],"doorCode":"4711"}"""
            )
            // Deleting a key reaches every event store on the kernel, so the subjects must be unique to this run.
            val (before, after, missing) = listOf("before", "after", "missing").map { "$name-$it" }
            registerPrevious(connection, name, unmarked, RECIPIENT_EVENT_ID)
            assertTrue(append(connection, name, before, before, readable.toString(), RECIPIENT_EVENT_ID).accepted())

            registerMarked(connection, name, RecipientRegistered::class)
            assertTrue(append(connection, name, after, after, readable.toString(), RECIPIENT_EVENT_ID).accepted())
            val nulls = """{"city":null,"fullName":null,"nicknames":null,"doorCode":null}"""
            assertTrue(append(connection, name, missing, missing, nulls, RECIPIENT_EVENT_ID).accepted())

            val stored = storedContent(store)
            assertEquals(readable, stored[before])
            assertEquals(readable, stored[after])
            assertEquals(
                RecipientRegistered(null, null, null, null),
                chronicleGson.fromJson(stored[missing], RecipientRegistered::class.java)
            )

            // Personal data stored under the subject's key becomes unreadable when the key is deleted.
            // Encrypted properties use another key, which this operation leaves in place.
            val compliance = ComplianceService(name, "default", connection.services.compliance)
            listOf(before, after).forEach { compliance.deleteEncryptionKey(it) }
            val erased = JsonParser.parseString("""{"city":"Oslo","fullName":"","nicknames":[],"doorCode":"4711"}""")
            assertEquals(listOf(erased, erased), storedContent(store).let { listOf(it[before], it[after]) })
        }
    }

    private suspend fun storedContent(store: EventStore) =
        store.eventLog.getFromSequenceNumber(EventSequenceNumber.first)
            .associate { it.context.eventSourceId to JsonParser.parseString(it.content) }

    private suspend fun keepsExplicitNull(connection: ChronicleConnection): Boolean {
        val descriptor = javaClass.getResourceAsStream("/chronicle/chronicle.desc")!!.use { ByteString.readFrom(it) }
        val response = connection.services.connection.checkCompatibility(Clients.CompatibilityRequest.newBuilder()
            .setClientType("Kotlin").setClientVersion("unknown").setProtocolVersion("unknown").setDescriptorSet(descriptor).build())
        // CI's 19.245 kernel accepts explicit null but omits its key. The storage path distinguishes it from
        // a missing key starting at 19.268.0. Check each readback against the behavior of the running kernel.
        val (major, minor) = response.serverVersion.split('.').mapNotNull(String::toIntOrNull)
        return major > 19 || (major == 19 && minor >= 268)
    }

    private suspend fun appendAndRead(
        connection: ChronicleConnection,
        store: EventStore,
        storeName: String,
        property: Property,
        phase: String,
        acceptsNull: Boolean,
        keepsExplicitNull: Boolean
    ): Pair<List<String>, List<ProductListingRevised>> {
        val omitted = """{"name":"Notebook"}"""
        assertTrue(append(connection, storeName, "$phase-first", phase, omitted).accepted())
        val duplicate = append(connection, storeName, "$phase-duplicate", phase, omitted)
        assertTrue(duplicate.errorsList.isEmpty(), duplicate.toString())
        assertEquals(
            if (property.storedDefault == null) emptyList() else listOf("UniqueProductListingValue"),
            duplicate.constraintNames()
        )
        val nullSources = if (property == Property.TEXT) listOf("$phase-null-a", "$phase-null-b") else listOf("$phase-null-a")
        nullSources.forEach { source ->
            val explicitNull = append(connection, storeName, source, phase, """{"name":"Notebook","${property.key}":null}""")
            if (property == Property.TEXT) {
                val outcome = if (explicitNull.accepted()) "accepted" else "rejected: ${explicitNull.constraintNames()}"
                println("[nullable unique text] $source: $outcome")
            }
            assertTrue(explicitNull.errorsList.isEmpty(), explicitNull.toString())
            assertEquals(if (acceptsNull) emptyList() else listOf("SchemaValidation"), explicitNull.constraintNames(), source)
        }

        val events = store.eventLog.getFromSequenceNumber(EventSequenceNumber.first)
            .filter { it.context.eventSourceId.startsWith("$phase-") }
        val omittedSources = if (duplicate.accepted()) listOf("$phase-first", "$phase-duplicate") else listOf("$phase-first")
        assertEquals(omittedSources + if (acceptsNull) nullSources else emptyList(), events.map { it.context.eventSourceId })
        events.drop(omittedSources.size).forEach { event ->
            val json = JsonParser.parseString(event.content).asJsonObject
            assertEquals(keepsExplicitNull, json.has(property.key), event.content)
            if (keepsExplicitNull) assertTrue(json[property.key].isJsonNull, event.content)
            val readBack = readProductListing(event.content)
            assertEquals(readProductListing(events.first().content), readBack)
            if (property == Property.TEXT) {
                val key = if (json.has(property.key)) "explicit null" else "missing"
                println("[nullable unique text] ${event.context.eventSourceId}: stored key $key; reader note=${readBack.note}")
            }
        }
        val content = events.take(omittedSources.size).map { it.content }
        content.forEach {
            val json = JsonParser.parseString(it).asJsonObject
            assertEquals(property.storedDefault != null, json.has(property.key), it)
            property.storedDefault?.let { value -> assertEquals(JsonParser.parseString(value), json[property.key]) }
        }
        return content to content.map(::readProductListing)
    }

    private fun readProductListing(content: String): ProductListingRevised =
        chronicleGson.fromJson(content, ProductListingRevised::class.java)

    private suspend fun append(
        connection: ChronicleConnection,
        name: String,
        source: String,
        stream: String,
        json: String,
        eventId: String = EVENT_ID
    ) =
        connection.services.eventSequences.append(Sequences.AppendRequest.newBuilder().apply {
            eventStore = name
            namespace = "default"
            eventSequenceId = EventSequenceId.eventLog.value
            correlationId = UUID.randomUUID().toBclGuid()
            eventSourceId = source
            eventStreamId = stream
            eventType = Sequences.EventType.newBuilder().setId(eventId).setGeneration(1).build()
            content = json
        }.build()).ensureSuccess("append event")

    private fun Sequences.AppendResponse.accepted() = errorsList.isEmpty() && constraintViolationsList.isEmpty()

    private fun Sequences.AppendResponse.constraintNames() = constraintViolationsList.map { it.constraintName }

    private suspend fun withStore(test: suspend (ChronicleConnection, EventStore, String) -> Unit) {
        val connectionString = System.getenv("CHRONICLE_INTEGRATION_CONNECTION_STRING")
        if (System.getenv("CI") != null) {
            assertTrue(connectionString != null, "CHRONICLE_INTEGRATION_CONNECTION_STRING must be set in CI")
        } else {
            assumeTrue(connectionString != null, "Set CHRONICLE_INTEGRATION_CONNECTION_STRING to run against a kernel")
        }
        val name = "NullableEvolution${UUID.randomUUID().toString().replace("-", "").take(12)}"
        ChronicleConnection(ChronicleConnectionString.parse(connectionString!!)).use { connection ->
            connection.connect()
            val ensured = connection.services.eventStores.ensureEventStore(
                Eventstores.EnsureEventStoreRequest.newBuilder().setName(name).build()
            )
            assertTrue(ensured.isAuthorized)
            assertTrue(ensured.validationResultsList.isEmpty(), ensured.validationResultsList.toString())
            assertTrue(ensured.exceptionMessagesList.isEmpty(), ensured.exceptionMessagesList.toString())
            test(connection, EventStore(name, "default", connection.services, connection.lifecycle), name)
        }
    }

    private suspend fun registerMarked(
        connection: ChronicleConnection,
        storeName: String,
        event: KClass<*> = ProductListingRevised::class
    ) {
        // Test the kernel's handling of the marker even when the test image advertises a prerelease.
        EventTypesService(storeName, connection.services.eventTypes) { "19.226.1" }.register(event)
    }

    private suspend fun registerPrevious(
        connection: ChronicleConnection,
        storeName: String,
        schema: String,
        eventId: String = EVENT_ID
    ) {
        val registration = Eventtypes.EventTypeRegistration.newBuilder()
            .setType(Eventtypes.EventType.newBuilder().setId(eventId).setGeneration(1))
            .setSchema(schema)
            .addGenerations(Eventtypes.EventTypeGenerationDefinition.newBuilder().setGeneration(1).setSchema(schema))
        val result = connection.services.eventTypes.registerEventTypes(
            Eventtypes.RegisterEventTypesRequest.newBuilder().setEventStore(storeName).addTypes(registration).build()
        )
        assertTrue(result.isAuthorized)
        assertTrue(result.validationResultsList.isEmpty(), result.validationResultsList.toString())
        assertTrue(result.exceptionMessagesList.isEmpty(), result.exceptionMessagesList.toString())
    }
}
