// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.events

import Cratis.Chronicle.Contracts.EventTypes.EventTypesGrpcKt
import Cratis.Chronicle.Contracts.EventTypes.Eventtypes
import io.cratis.chronicle.compliance.Pii
import io.cratis.chronicle.confidentiality.Encrypted
import io.cratis.fundamentals.concepts.ConceptAs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.LocalDate
import java.util.UUID
import kotlin.reflect.KClass
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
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

    @EventType(id = "CatalogProduct", generation = 1)
    private class DeclaredDefaults(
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

    @EventType(id = "CatalogProduct", generation = 2)
    private data class WithoutDefaults(
        val price: Double, val units: Long, val available: Boolean, val quantities: List<Int>,
        val details: UnannotatedDetails, val variants: List<UnannotatedDetails>, val status: Status,
        val day: LocalDate, val supplier: UUID, val region: Region, val category: String
    )

    @EventType
    private data class ProtectedDefaults(
        @Pii @PropertyDefault("\"unassigned\"") val contact: String,
        @Encrypted @PropertyDefault("\"unassigned\"") val reference: String
    )

    @Test
    fun `registration keeps defaults on their generation and leaves both wire schemas unchanged`() = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()
        val request = slot<Eventtypes.RegisterEventTypesRequest>()
        coEvery { stub.registerEventTypes(capture(request), any()) } returns success

        EventTypesService("my-store", stub).register(DeclaredDefaults::class, WithoutDefaults::class)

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

    @ParameterizedTest
    @MethodSource("invalidRegistrations")
    fun `registration refuses invalid declarations without calling the kernel`(
        event: KClass<*>, property: String, guidance: String
    ) = runBlocking {
        val stub = mockk<EventTypesGrpcKt.EventTypesCoroutineStub>()

        val error = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { EventTypesService("my-store", stub).register(event) }
        }

        assertTrue(error.message.orEmpty().contains("'${event.simpleName}'"))
        assertTrue(error.message.orEmpty().contains("'$property'"))
        assertTrue(error.message.orEmpty().contains(guidance), error.message)
        coVerify(exactly = 0) { stub.registerEventTypes(any(), any()) }
    }

    @EventType private data class UnquotedText(@PropertyDefault("NOK") val value: String)
    @EventType private data class NonJson(@PropertyDefault("[1,]") val value: List<Int>)
    @EventType private data class NullDefault(@PropertyDefault("null") val value: String?)
    @EventType private data class NonText(@PropertyDefault("9") val value: String)
    @EventType private data class FractionAsInt(@PropertyDefault("12.5") val value: Long)
    @EventType private data class OutOfRange(@PropertyDefault("9223372036854775808") val value: Long)
    @EventType private data class NonFinite(@PropertyDefault("1e999") val value: Double)
    @EventType private data class NonBoolean(@PropertyDefault("\"true\"") val value: Boolean)
    @EventType private data class WrongItemType(@PropertyDefault("[true]") val value: List<Int>)
    @EventType private data class WrongMemberType(@PropertyDefault("""{"currency~code":4}""") val value: PriceDetails)
    @EventType private data class UnknownOrdinal(@PropertyDefault("2") val value: Status)
    @EventType private data class InvalidDate(@PropertyDefault("\"2026-02-30\"") val value: LocalDate)
    @EventType private data class InvalidUuid(@PropertyDefault("\"1-2-3-4-5\"") val value: UUID)
    @EventType private data class WrongConceptType(@PropertyDefault("12") val value: Region)
    @EventType private data class DefaultsInMap(val value: Map<String, List<PriceDetails>>)

    companion object {
        private val success = Eventtypes.CommandResult.newBuilder().setIsAuthorized(true).build()

        @JvmStatic
        fun singleRegistrations(): List<Arguments> = listOf(
            Arguments.of(JavaPropertyDefaultEvents.PriceChanged::class, mapOf("/properties/price" to "12.5")),
            Arguments.of(JavaPropertyDefaultEvents.CurrencyChanged::class, mapOf("/properties/currency" to "\"NOK\"")),
            // Like the TypeScript client, forward protected declarations. The kernel decides if an
            // in-place addition may use one; nothing is placed in the schema.
            Arguments.of(ProtectedDefaults::class, mapOf(
                "/properties/contact" to "\"unassigned\"", "/properties/reference" to "\"unassigned\""
            ))
        )

        @JvmStatic
        fun invalidRegistrations(): List<Arguments> = listOf(
            Arguments.of(UnquotedText::class, "value", "@PropertyDefault(\"\\\"NOK\\\"\")"),
            Arguments.of(NonJson::class, "value", "not valid JSON"),
            Arguments.of(NullDefault::class, "value", "nullable property type"),
            Arguments.of(NonText::class, "value", "quoted JSON string"),
            Arguments.of(FractionAsInt::class, "value", "whole JSON number"),
            Arguments.of(OutOfRange::class, "value", "signed 64-bit range"),
            Arguments.of(NonFinite::class, "value", "finite JSON number"),
            Arguments.of(NonBoolean::class, "value", "JSON true or false"),
            Arguments.of(WrongItemType::class, "value", "JSON array"),
            Arguments.of(WrongMemberType::class, "value", "JSON object"),
            Arguments.of(UnknownOrdinal::class, "value", "ordinal declared by the enum"),
            Arguments.of(InvalidDate::class, "value", "quoted ISO 8601 date"),
            Arguments.of(InvalidUuid::class, "value", "quoted UUID"),
            Arguments.of(WrongConceptType::class, "value", "quoted JSON string"),
            Arguments.of(DefaultsInMap::class, "PriceDetails.currency~code", "not addressable")
        )
    }
}
