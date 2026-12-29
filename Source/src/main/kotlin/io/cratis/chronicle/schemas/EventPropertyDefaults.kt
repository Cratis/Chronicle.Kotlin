// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.schemas

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.Strictness
import io.cratis.chronicle.events.PropertyDefault
import java.lang.reflect.Constructor
import kotlin.reflect.KClass
import kotlin.reflect.KParameter
import kotlin.reflect.KProperty1
import kotlin.reflect.KType
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.javaField

private val strictJson = GsonBuilder().setStrictness(Strictness.STRICT).create()

/** A schema string fallback that does not describe the actual wire type. */
internal class ForeignStringSchema : LinkedHashMap<String, Any>() {
    init { put("type", "string") }
}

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
        val type = validationSchema(schema)
        val value = parseDefault(property.name, annotation.value, type)
        if (value.isJsonNull) {
            invalid(property.name, "JSON null is not a default; use a nullable property type instead.")
        }
        val fits = PropertyDefaultValue.fits(value, type) { foreignType ->
            invalid(property.name, "the property type does not support defaults; ${PropertyDefaultValue.example(foreignType)}.")
        }
        if (!fits) {
            invalid(property.name, "the default does not fit the property type; ${PropertyDefaultValue.example(type)}.")
        }
        defaults[path] = annotation.value
    }

    // Keep the schema sent to the kernel unchanged; distinguish fallbacks only during validation.
    private fun validationSchema(schema: Map<*, *>): JsonObject = JsonObject().apply {
        schema.forEach { (key, value) ->
            add(key as String, if (value is Map<*, *>) validationSchema(value) else strictJson.toJsonTree(value))
        }
        if (schema is ForeignStringSchema) addProperty("type", PropertyDefaultValue.FOREIGN_TYPE)
    }

    private fun parseDefault(property: String, json: String, type: JsonObject): JsonElement = try {
        strictJson.fromJson(json, JsonElement::class.java) ?: invalidJson(property, type)
    } catch (_: JsonParseException) {
        invalidJson(property, type)
    }

    private fun invalidJson(property: String, type: JsonObject): Nothing =
        invalid(property, "the default is not valid JSON; ${PropertyDefaultValue.example(type)}.")

    fun rejectUnboundConstructorDefaults(owner: KClass<*>, properties: Collection<KProperty1<*, *>>) {
        val owners = generateSequence<Class<*>>(owner.java) { it.applicationSuperclass() }
        for (declaringClass in owners) ifLoadable {
            if (declaringClass.isAnnotationPresent(Metadata::class.java)) {
                rejectUnboundKotlinDefaults(declaringClass.kotlin, properties)
            } else {
                rejectUnboundJavaDefaults(declaringClass)
            }
        }
    }

    private fun Class<*>.applicationSuperclass(): Class<*>? = superclass?.takeUnless {
        val loader = it.classLoader
        loader == null || loader == ClassLoader.getPlatformClassLoader() || it.name.startsWith("kotlin.")
    }

    private fun rejectUnboundKotlinDefaults(owner: KClass<*>, properties: Collection<KProperty1<*, *>>) {
        val primary = owner.primaryConstructor
        for (constructor in owner.constructors) {
            val parameter = constructor.parameters.firstOrNull { parameter ->
                val annotation = parameter.findAnnotation<PropertyDefault>() ?: return@firstOrNull false
                constructor != primary || properties.none { it.bindsDefault(owner, parameter, annotation) }
            } ?: continue
            invalid(
                parameter.name ?: "#${parameter.index + 1}",
                "this constructor parameter is not addressable in the event schema; " +
                    "annotate a primary constructor property or the property directly."
            )
        }
    }

    // A same-named inherited property resolves defaults against its own declaring class.
    private fun KProperty1<*, *>.bindsDefault(owner: KClass<*>, parameter: KParameter, annotation: PropertyDefault): Boolean =
        name == parameter.name && javaField?.declaringClass == owner.java && defaultAnnotation(owner) == annotation

    private fun rejectUnboundJavaDefaults(owner: Class<*>) {
        for (constructor in owner.declaredConstructors) {
            for ((index, parameter) in constructor.parameters.withIndex()) {
                val annotation = parameter.getAnnotation(PropertyDefault::class.java) ?: continue
                if (constructor.defaultComesFromRecordComponent(index, annotation)) continue
                invalid(
                    if (parameter.isNamePresent) parameter.name else "#${index + 1}",
                    "this constructor parameter is not addressable in the event schema; annotate the field instead."
                )
            }
        }
    }

    private fun Constructor<*>.defaultComesFromRecordComponent(index: Int, annotation: PropertyDefault): Boolean {
        val components = declaringClass.recordComponents ?: return false
        if (!parameterTypes.contentEquals(components.map { it.type }.toTypedArray())) return false
        // An annotated record component also carries the annotation on its backing field.
        return declaringClass.getDeclaredField(components[index].name).getAnnotation(PropertyDefault::class.java) == annotation
    }

    /** Rejects declarations below a branch the schema does not describe, such as a map value. */
    fun rejectUnaddressable(type: KType) {
        inspectUnaddressable(type, mutableSetOf())
    }

    fun rejectUnaddressableMembers(owner: KClass<*>) {
        inspectMembers(owner, mutableSetOf(owner))
    }

    private fun inspectUnaddressable(type: KType, visited: MutableSet<KClass<*>>) {
        ifLoadable {
            type.arguments.mapNotNull { it.type }.forEach { inspectUnaddressable(it, visited) }
            val cls = type.classifier as? KClass<*> ?: return@ifLoadable
            if (cls.java.name.startsWith("java.") || cls.java.name.startsWith("kotlin.")) return@ifLoadable
            if (visited.add(cls)) inspectMembers(cls, visited)
        }
    }

    private fun inspectMembers(owner: KClass<*>, visited: MutableSet<KClass<*>>) = ifLoadable {
        val members = owner.memberProperties
        rejectUnboundConstructorDefaults(owner, members)
        for (property in members) {
            if (property.defaultAnnotation(owner) != null) {
                invalid("${owner.simpleName}.${property.name}", "this property is not addressable in the event schema; declare defaults only on properties represented in the schema.")
            }
            inspectUnaddressable(property.returnType, visited)
        }
    }

    private inline fun ifLoadable(inspect: () -> Unit) {
        // Extra reflection for defaults must not make a previously inspectable schema fail
        // registration. Invalid declarations we can inspect still fail.
        try {
            inspect()
        } catch (_: NoClassDefFoundError) {
        } catch (_: TypeNotPresentException) {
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
