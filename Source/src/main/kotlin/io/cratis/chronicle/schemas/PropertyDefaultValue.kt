// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.schemas

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import io.cratis.chronicle.json.chronicleGson
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import java.util.Base64

/** Checks JSON against the client's wire schema without deserializing any application type. */
internal object PropertyDefaultValue {
    const val FOREIGN_TYPE = "foreign-type"

    private val wholeLiteral = Regex("-?[0-9]+")
    private val guid = Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}", RegexOption.IGNORE_CASE)
    private val noConstraints = JsonObject()

    fun fits(value: JsonElement, schema: JsonObject, rejectForeign: (JsonObject) -> Nothing): Boolean {
        val format = schema.format()
        return when (schema.kind()) {
            FOREIGN_TYPE -> rejectForeign(schema)
            "array" -> value.isJsonArray && value.asJsonArray.all {
                fits(it, schema.getAsJsonObject("items") ?: noConstraints, rejectForeign)
            }
            "object" -> value.isJsonObject && fitsObject(value.asJsonObject, schema.getAsJsonObject("properties"), rejectForeign)
            "string" -> value.isJsonPrimitive && value.asJsonPrimitive.isString && fitsString(value, format)
            "integer" -> fitsInteger(value, schema, format)
            "number" -> fitsNumber(value, format)
            "boolean" -> value.isJsonPrimitive && value.asJsonPrimitive.isBoolean
            else -> fitsUnconstrained(value)
        }
    }

    private fun fitsObject(value: JsonObject, properties: JsonObject?, rejectForeign: (JsonObject) -> Nothing): Boolean =
        value.entrySet().all { (name, entry) ->
            val property = properties?.getAsJsonObject(name)
            when {
                property == null -> fitsUnconstrained(entry)
                entry.isJsonNull -> property.get("format")?.asString?.endsWith('?') == true
                else -> fits(entry, property, rejectForeign)
            }
        }

    private fun fitsUnconstrained(value: JsonElement): Boolean = when {
        value.isJsonArray -> value.asJsonArray.all(::fitsUnconstrained)
        value.isJsonObject -> value.asJsonObject.entrySet().all { (_, member) -> fitsUnconstrained(member) }
        value.isJsonPrimitive && value.asJsonPrimitive.isNumber -> fitsNumber(value, null)
        else -> true
    }

    private fun fitsInteger(value: JsonElement, schema: JsonObject, format: String?): Boolean {
        val number = numberLiteral(value)?.toLongOrNull() ?: return false
        schema.getAsJsonArray("enum")?.let { return it.any { ordinal -> ordinal.asLong == number } }
        return when (format) {
            "byte" -> number in Byte.MIN_VALUE.toLong()..Byte.MAX_VALUE.toLong()
            "int16" -> number in Short.MIN_VALUE.toLong()..Short.MAX_VALUE.toLong()
            "int32" -> number in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()
            else -> true
        }
    }

    private fun fitsNumber(value: JsonElement, format: String?): Boolean {
        val literal = numberLiteral(value) ?: return false
        if (wholeLiteral.matches(literal) && literal.toLongOrNull() == null) return false
        return when (format) {
            "float" -> literal.toFloatOrNull()?.isFinite() == true
            else -> literal.toDoubleOrNull()?.isFinite() == true
        }
    }

    private fun numberLiteral(value: JsonElement): String? =
        if (value.isJsonPrimitive && value.asJsonPrimitive.isNumber) value.asString else null

    private fun fitsString(value: JsonElement, format: String?): Boolean = try {
        val text = value.asString
        when (format) {
            "guid" -> guid.matches(text)
            "date-time" -> { LocalDateTime.parse(text); true }
            "date-time-offset" -> { OffsetDateTime.parse(text); true }
            "date" -> { LocalDate.parse(text); true }
            "time" -> { LocalTime.parse(text); true }
            "duration" -> { chronicleGson.fromJson(value, Duration::class.java); true }
            "byte-array" -> Base64.getEncoder().encodeToString(Base64.getDecoder().decode(text)) == text
            else -> true
        }
    } catch (_: DateTimeParseException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: JsonParseException) {
        false
    }

    fun example(schema: JsonObject): String = when (schema.kind()) {
        FOREIGN_TYPE -> "use a nullable property or a new generation instead"
        "string" -> stringExample(schema.format())
        "integer" -> when {
            schema.has("enum") -> "use a JSON integer ordinal declared by the enum, not its name"
            schema.format() == "byte" -> "use a whole JSON number in the signed 8-bit range"
            schema.format() == "int16" -> "use a whole JSON number in the signed 16-bit range"
            schema.format() == "int32" -> "use a whole JSON number in the signed 32-bit range"
            else -> "use a whole JSON number in the signed 64-bit range"
        }
        "number" -> "use a finite JSON number such as 12.5 (whole literals must fit the signed 64-bit range)"
        "boolean" -> "use JSON true or false without quotes"
        "array" -> "use a JSON array whose elements fit the item type"
        "object" -> "use a JSON object whose members fit their declared types"
        else -> "use JSON matching the property's wire type"
    }

    private fun stringExample(format: String?): String = when (format) {
        "guid" -> "use a quoted UUID, such as @PropertyDefault(\"\\\"f81d4fae-7dec-11d0-a765-00a0c91e6bf6\\\"\")"
        "date-time" -> "use a quoted ISO 8601 date and time without an offset"
        "date-time-offset" -> "use a quoted ISO 8601 date and time with an offset"
        "date" -> "use a quoted ISO 8601 date"
        "time" -> "use a quoted ISO 8601 time"
        "duration" -> "use a quoted duration in TimeSpan format"
        "byte-array" -> "use a quoted, padded Base64 string"
        else -> "use a quoted JSON string, such as @PropertyDefault(\"\\\"NOK\\\"\")"
    }

    private fun JsonObject.format(): String? = get("format")?.asString?.removeSuffix("?")
    private fun JsonObject.kind(): String? = get("type")?.asString
}
