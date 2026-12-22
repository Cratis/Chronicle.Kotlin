// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.schemas

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.Strictness
import io.cratis.chronicle.events.PropertyDefault
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.KType
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.javaField

private val strictJson = GsonBuilder().setStrictness(Strictness.STRICT).create()

/** Collects declarations for one event generation without adding defaults to its structural schema. */
internal class EventPropertyDefaults(private val eventType: String) {
    private val defaults = mutableMapOf<String, String>()
    val values: Map<String, String> get() = defaults
    var path: String = ""
        private set

    fun <T> at(segment: String, action: () -> T): T {
        val parent = path
        path += segment
        try {
            return action()
        } finally {
            path = parent
        }
    }

    fun collect(owner: KClass<*>, property: KProperty1<*, *>, schema: Map<String, Any>) {
        val annotation = property.defaultAnnotation(owner) ?: return
        val type = strictJson.toJsonTree(schema).asJsonObject
        val value = parseDefault(property.name, annotation.value, type)
        if (value.isJsonNull) {
            invalid(property.name, "JSON null is not a default; use a nullable property type instead.")
        }
        if (!PropertyDefaultValue.fits(value, type)) {
            invalid(property.name, "the default does not fit the property type; ${PropertyDefaultValue.example(type)}.")
        }
        defaults[path] = annotation.value
    }

    private fun parseDefault(property: String, json: String, type: JsonObject): JsonElement = try {
        strictJson.fromJson(json, JsonElement::class.java) ?: invalidJson(property, type)
    } catch (_: JsonParseException) {
        invalidJson(property, type)
    }

    private fun invalidJson(property: String, type: JsonObject): Nothing =
        invalid(property, "the default is not valid JSON; ${PropertyDefaultValue.example(type)}.")

    /** Rejects declarations below a branch the schema does not describe, such as a map value. */
    fun rejectUnaddressable(type: KType) {
        inspectUnaddressable(type, mutableSetOf())
    }

    fun rejectUnaddressableMembers(owner: KClass<*>) {
        inspectMembers(owner, mutableSetOf(owner))
    }

    private fun inspectUnaddressable(type: KType, visited: MutableSet<KClass<*>>) {
        type.arguments.mapNotNull { it.type }.forEach { inspectUnaddressable(it, visited) }
        val cls = type.classifier as? KClass<*> ?: return
        if (cls.java.name.startsWith("java.") || cls.java.name.startsWith("kotlin.")) return
        if (visited.add(cls)) inspectMembers(cls, visited)
    }

    private fun inspectMembers(owner: KClass<*>, visited: MutableSet<KClass<*>>) {
        for (property in owner.memberProperties) {
            if (property.defaultAnnotation(owner) != null) {
                invalid("${owner.simpleName}.${property.name}", "this property is not addressable in the event schema; declare defaults only on properties represented in the schema.")
            }
            inspectUnaddressable(property.returnType, visited)
        }
    }

    private fun invalid(property: String, reason: String): Nothing =
        throw IllegalArgumentException("Event type '$eventType', property '$property' at '$path': @PropertyDefault $reason")
}

internal fun rejectReadModelPropertyDefaults(cls: KClass<*>) {
    val property = cls.declaredMemberProperties.firstOrNull { it.defaultAnnotation(cls) != null } ?: return
    throw IllegalArgumentException(
        "Read model '${cls.simpleName}', property '${property.name}': @PropertyDefault is only supported on event properties; remove it from the read model."
    )
}

internal fun KProperty1<*, *>.defaultAnnotation(owner: KClass<*>): PropertyDefault? {
    // Java record components propagate FIELD annotations to the backing field, just like an
    // explicitly annotated Java field. Kotlin favors the constructor parameter over either target.
    findAnnotation<PropertyDefault>()?.let { return it }
    javaField?.getAnnotation(PropertyDefault::class.java)?.let { return it }
    val declaringClass = javaField?.declaringClass ?: owner.java
    if (!declaringClass.isAnnotationPresent(Metadata::class.java)) return null
    return declaringClass.kotlin.primaryConstructor?.parameters
        ?.firstOrNull { it.name == name }?.findAnnotation<PropertyDefault>()
}
