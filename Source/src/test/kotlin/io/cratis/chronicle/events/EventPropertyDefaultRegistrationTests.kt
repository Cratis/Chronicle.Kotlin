// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import com.google.gson.JsonParser

import io.cratis.chronicle.compliance.Pii
import io.cratis.chronicle.confidentiality.Encrypted
import io.cratis.fundamentals.concepts.ConceptAs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.math.BigDecimal
import java.net.URI
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlin.reflect.KClass
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource

internal data class PriceDetails(@PropertyDefault("\"NOK\"") val `currency~code`: String)

class EventPropertyDefaultRegistrationTests {
    private enum class Status {
        New, Used;

        init { error("Registration must not initialize enum values") }
    }
    private data class Region(val code: String) : ConceptAs<String> {
        override fun value(): String = error("Registration must not evaluate a concept")
    }

    @EventType(id = "CatalogProductListed", generation = 1)
    private class CatalogProductOriginallyListed(
        @PropertyDefault("12.5") val price: Double = error("Registration must not evaluate constructor defaults"),
        @PropertyDefault("9223372036854775807") val units: Long,
        @PropertyDefault("true") val available: Boolean,
        @PropertyDefault("[1,2]") val quantities: List<Int>,
        @PropertyDefault("""{"currency~code":"EUR"}""") val details: PriceDetails,
        val variants: List<PriceDetails>,
        @PropertyDefault("1") val status: Status,
        @PropertyDefault("\"2026-05-01\"") val day: LocalDate,
        @PropertyDefault("\"00000000-0000-0000-0000-000000000001\"") val supplier: UUID,
        @PropertyDefault("\"EU\"") val region: Region
    ) {
        @PropertyDefault("\"standard\"")
        val category: String = error("Registration must not run the event initializer")
    }

    private data class UnannotatedDetails(val `currency~code`: String)

    @EventType(id = "CatalogProductListed", generation = 2)
    private data class CatalogProductListed(
        val price: Double, val units: Long, val available: Boolean, val quantities: List<Int>,
        val details: UnannotatedDetails, val variants: List<UnannotatedDetails>, val status: Status,
        val day: LocalDate, val supplier: UUID, val region: Region, val category: String
    )

    @EventType
    private data class SupplierContactRecorded(
        @Pii @PropertyDefault("\"unassigned\"") val contact: String,
        @Encrypted @PropertyDefault("\"unassigned\"") val reference: String
    )

    @Test
    fun `registration keeps defaults on their generation and leaves both wire schemas unchanged`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterEventTypesRequest>()
        coEvery { stub.registerEventTypes(capture(request), any()) } returns success

        EventTypesService("my-store", stub).register(CatalogProductOriginallyListed::class, CatalogProductListed::class)

        val registration = request.captured.typesList.single()
        val generations = registration.generationsList.associateBy { it.generation }
        assertEquals(generations.getValue(2).schema, registration.schema)
        assertEquals(generations.getValue(2).schema, generations.getValue(1).schema)
        assertTrue(generations.getValue(2).propertyDefaultsMap.isEmpty())
        assertEquals(
            mapOf(
                "/properties/price" to "12.5",
                "/properties/units" to "9223372036854775807",
                "/properties/available" to "true",
                "/properties/quantities" to "[1,2]",
                "/properties/details" to """{"currency~code":"EUR"}""",
                "/properties/details/properties/currency~0code" to "\"NOK\"",
                "/properties/variants/items/properties/currency~0code" to "\"NOK\"",
                "/properties/status" to "1",
                "/properties/day" to "\"2026-05-01\"",
                "/properties/supplier" to "\"00000000-0000-0000-0000-000000000001\"",
                "/properties/region" to "\"EU\"",
                "/properties/category" to "\"standard\""
            ),
            generations.getValue(1).propertyDefaultsMap
        )
    }

    @EventType
    private data class CatalogCurrencyChanged(val currency: String = "USD")

    @Test
    fun `a constructor default without the annotation is not proposed`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterEventTypesRequest>()
        coEvery { stub.registerEventTypes(capture(request), any()) } returns success

        EventTypesService("my-store", stub).register(CatalogCurrencyChanged::class)

        val registration = request.captured.typesList.single()
        val generation = registration.generationsList.single()
        assertTrue(generation.propertyDefaultsMap.isEmpty())
        for (schema in listOf(registration.schema, generation.schema)) {
            val currency = JsonParser.parseString(schema).asJsonObject.getAsJsonObject("properties")
                .getAsJsonObject("currency")
            assertFalse(currency.has("default"))
        }
    }

    @ParameterizedTest
    @MethodSource("singleRegistrations")
    fun `single registration sends declared defaults for the kernel to decide whether to apply`(
        event: KClass<*>, expected: Map<String, String>
    ) = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterSingleEventTypeRequest>()
        coEvery { stub.registerSingleEventType(capture(request), any()) } returns success

        EventTypesService("my-store", stub).registerSingle(event)

        assertEquals(expected, request.captured.type.generationsList.single().propertyDefaultsMap)
    }

    @Test
    fun `registration does not require loading optional dependencies inside a map value type`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterSingleEventTypeRequest>()
        coEvery { stub.registerSingleEventType(capture(request), any()) } returns success
        val fixtures = JavaPropertyDefaultEvents::class.java.name
        val eventType = JavaPropertyDefaultEvents.CatalogTagsAdded::class.java.name
        val tagType = JavaPropertyDefaultEvents.CatalogTag::class.java.name
        val optionalType = OptionalCatalogDependency::class.java.name
        val loader = object : ClassLoader(javaClass.classLoader) {
            override fun loadClass(name: String, resolve: Boolean): Class<*> = when (name) {
                optionalType -> throw ClassNotFoundException(name)
                fixtures, eventType, tagType -> {
                    findLoadedClass(name) ?: requireNotNull(parent.getResourceAsStream(name.replace('.', '/') + ".class"))
                        .use { it.readBytes() }
                        .let { defineClass(name, it, 0, it.size) }
                }
                else -> super.loadClass(name, resolve)
            }
        }

        EventTypesService("my-store", stub).registerSingle(loader.loadClass(eventType).kotlin)

        assertEquals("CatalogTagsAdded", request.captured.type.type.id)
        assertEquals("string", JsonParser.parseString(request.captured.type.schema).asJsonObject
            .getAsJsonObject("properties").getAsJsonObject("tags").get("type").asString)
        assertTrue(request.captured.type.generationsList.single().propertyDefaultsMap.isEmpty())
    }

    @ParameterizedTest
    @MethodSource("invalidRegistrations")
    fun `registration refuses invalid declarations without calling the kernel`(
        event: KClass<*>, property: String, guidance: String
    ) {
        val error = assertRegistrationRefused(event)
        assertTrue(error.message.orEmpty().contains("'$property'"))
        assertTrue(error.message.orEmpty().contains(guidance), error.message)
    }

    data class UnaddressableRegistration(val event: KClass<*>, val property: String, val guidance: String, val defaultValue: String)

    @ParameterizedTest
    @MethodSource("unaddressableRegistrations")
    fun `registration refuses unaddressable defaults without revealing their values`(registration: UnaddressableRegistration) {
        val error = assertRegistrationRefused(registration.event)
        assertTrue(error.message.orEmpty().contains("'${registration.property}'"))
        assertTrue(error.message.orEmpty().contains(registration.guidance), error.message)
        assertFalse(error.message.orEmpty().contains(registration.defaultValue))
    }

    private fun assertRegistrationRefused(event: KClass<*>): IllegalArgumentException = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        coEvery { stub.registerEventTypes(any(), any()) } returns success

        val error = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { EventTypesService("my-store", stub).register(event) }
        }

        assertTrue(error.message.orEmpty().contains("'${event.simpleName}'"))
        coVerify(exactly = 0) { stub.registerEventTypes(any(), any()) }
        error
    }

    @EventType private data class ProductCurrencySelected(@PropertyDefault("NOK") val value: String)
    @EventType private data class StockQuantitiesCounted(@PropertyDefault("[1,]") val value: List<Int>)
    @EventType private data class SupplierReferenceAssigned(@PropertyDefault("null") val value: String?)
    @EventType private data class ProductLabelPrinted(@PropertyDefault("9") val value: String)
    @EventType private data class StockUnitsAdjusted(@PropertyDefault("12.5") val value: Long)
    @EventType private data class StockUnitsCounted(@PropertyDefault("9223372036854775808") val value: Long)
    @EventType private data class ProductPriceQuoted(@PropertyDefault("1e999") val value: Double)
    @EventType private data class ProductAvailabilityChanged(@PropertyDefault("\"true\"") val value: Boolean)
    @EventType private data class StockQuantitiesAdjusted(@PropertyDefault("[true]") val value: List<Int>)
    @EventType private data class ProductPriceDetailsRecorded(@PropertyDefault("""{"currency~code":4}""") val value: PriceDetails)
    @EventType private data class ProductConditionAssessed(@PropertyDefault("2") val value: Status)
    @EventType private data class ProductReleaseScheduled(@PropertyDefault("\"2026-02-30\"") val value: LocalDate)
    @EventType private data class SupplierIdentified(@PropertyDefault("\"1-2-3-4-5\"") val value: UUID)
    @EventType private data class ProductRegionAssigned(@PropertyDefault("12") val value: Region)
    @EventType private data class RegionalPricesPublished(val value: Map<String, List<PriceDetails>>)

    @EventType private data class SupplierPricesPublished(@PropertyDefault("""{"NOK":19.90}""") val value: Map<String, Double>)
    @EventType private data class StorePricesPublished(@PropertyDefault("\"NOK\"") val value: Map<String, Double>?)
    @EventType private data class WarehouseCountsPublished(@PropertyDefault("\"1\"") val value: IntArray)
    @EventType private data class StorePricesCompared(@PropertyDefault("""["NOK"]""") val value: List<Map<String, Double>>)

    @EventType private data class ProductPriceRecorded(val value: Double) {
        constructor(@PropertyDefault("0.1") value: Int) : this(value.toDouble())
    }

    @EventType private class ProductLabelRecorded(@PropertyDefault("\"NOK\"") label: String) {
        val value = label
    }

    private data class QuotedAmount<T>(@PropertyDefault("\"NOK\"") val value: T)
    private data class Quoted<T>(val value: T)
    private open class PriceFact(val price: Double)

    @EventType private data class PriceRecorded(val price: QuotedAmount<Double>)
    @EventType private data class PriceDetailsRecorded(val price: Quoted<PriceDetails>)
    @EventType private class SupplierPriceRecorded(@PropertyDefault("19.90") price: Double) : PriceFact(price)

    @EventType private data class DiscountApplied(@PropertyDefault("0.1") val value: Double?)
    @EventType private data class SalePriceRecorded(@PropertyDefault("19.90") val value: BigDecimal)
    @EventType private data class StoreOpeningScheduled(@PropertyDefault("\"09:30:00\"") val value: LocalTime)

    @EventType private data class CatalogLinkPublished(@PropertyDefault("\"https://example.com/catalog\"") val value: URI)

    companion object {
        private val success = Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

        @JvmStatic
        fun singleRegistrations(): List<Arguments> = listOf(
            Arguments.of(JavaPropertyDefaultEvents.PriceChanged::class, mapOf("/properties/price" to "12.5")),
            Arguments.of(JavaPropertyDefaultEvents.CurrencyChanged::class, mapOf("/properties/currency" to "\"NOK\"")),
            Arguments.of(DiscountApplied::class, mapOf("/properties/value" to "0.1")),
            Arguments.of(SalePriceRecorded::class, mapOf("/properties/value" to "19.90")),
            Arguments.of(StoreOpeningScheduled::class, mapOf("/properties/value" to "\"09:30:00\"")),
            Arguments.of(CatalogLinkPublished::class, mapOf("/properties/value" to "\"https://example.com/catalog\"")),
            // Like the TypeScript client, forward protected declarations. The kernel decides if an
            // in-place addition may use one; nothing is placed in the schema.
            Arguments.of(SupplierContactRecorded::class, mapOf(
                "/properties/contact" to "\"unassigned\"", "/properties/reference" to "\"unassigned\""
            ))
        )

        @JvmStatic
        fun unaddressableRegistrations(): List<UnaddressableRegistration> = listOf(
            UnaddressableRegistration(PriceRecorded::class, "value", "does not support defaults", "NOK"),
            UnaddressableRegistration(PriceDetailsRecorded::class, "PriceDetails.currency~code", "not addressable", "NOK"),
            UnaddressableRegistration(SupplierPriceRecorded::class, "price", "primary constructor property", "19.90")
        )

        @JvmStatic
        fun invalidRegistrations(): List<Arguments> = listOf(
            Arguments.of(ProductCurrencySelected::class, "value", "@PropertyDefault(\"\\\"NOK\\\"\")"),
            Arguments.of(StockQuantitiesCounted::class, "value", "not valid JSON"),
            Arguments.of(SupplierReferenceAssigned::class, "value", "nullable property type"),
            Arguments.of(ProductLabelPrinted::class, "value", "quoted JSON string"),
            Arguments.of(StockUnitsAdjusted::class, "value", "whole JSON number"),
            Arguments.of(StockUnitsCounted::class, "value", "signed 64-bit range"),
            Arguments.of(ProductPriceQuoted::class, "value", "finite JSON number"),
            Arguments.of(ProductAvailabilityChanged::class, "value", "JSON true or false"),
            Arguments.of(StockQuantitiesAdjusted::class, "value", "JSON array"),
            Arguments.of(ProductPriceDetailsRecorded::class, "value", "JSON object"),
            Arguments.of(ProductConditionAssessed::class, "value", "ordinal declared by the enum"),
            Arguments.of(ProductReleaseScheduled::class, "value", "quoted ISO 8601 date"),
            Arguments.of(SupplierIdentified::class, "value", "quoted UUID"),
            Arguments.of(ProductRegionAssigned::class, "value", "quoted JSON string"),
            Arguments.of(RegionalPricesPublished::class, "PriceDetails.currency~code", "not addressable"),
            Arguments.of(SupplierPricesPublished::class, "value", "nullable property or a new generation"),
            Arguments.of(StorePricesPublished::class, "value", "nullable property or a new generation"),
            Arguments.of(WarehouseCountsPublished::class, "value", "nullable property or a new generation"),
            Arguments.of(StorePricesCompared::class, "value", "nullable property or a new generation"),
            Arguments.of(ProductPriceRecorded::class, "value", "primary constructor property"),
            Arguments.of(ProductLabelRecorded::class, "label", "primary constructor property")
        )
    }
}
