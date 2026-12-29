// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

@file:Suppress("DEPRECATION")

package io.cratis.chronicle.schemas

import com.google.gson.Gson
import io.cratis.chronicle.compliance.Pii
import io.cratis.chronicle.compliance.PiiNotSupportedOnEventSourceId
import io.cratis.chronicle.confidentiality.Encrypted
import io.cratis.chronicle.confidentiality.EncryptedNotSupportedOnEventSourceId
import io.cratis.chronicle.confidentiality.EncryptionScope
import io.cratis.chronicle.confidentiality.PiiAndEncryptedCombinedNotSupported
import io.cratis.fundamentals.concepts.ConceptAs
import io.cratis.chronicle.concepts.EventSourceId
import io.cratis.chronicle.events.CompensationFor
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.geospatial.LineString
import io.cratis.chronicle.geospatial.Point
import io.cratis.chronicle.geospatial.Polygon
import io.cratis.fundamentals.geospatial.LineString as FundamentalsLineString
import io.cratis.fundamentals.geospatial.Point as FundamentalsPoint
import io.cratis.fundamentals.geospatial.Polygon as FundamentalsPolygon
import java.math.BigDecimal
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.reflect.KAnnotatedElement
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.KType
import kotlin.reflect.full.allSupertypes
import kotlin.reflect.full.createType
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.isSubclassOf
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.javaField

private val gson = Gson()
private val integerTypes = setOf(Int::class, Long::class, Short::class, Byte::class)
private val numberTypes = setOf(Double::class, Float::class, BigDecimal::class)

// Gson's text adapters for types not already represented by Chronicle's schema formats.
private val unformattedTextTypes = setOf(
    String::class, Char::class, StringBuilder::class, StringBuffer::class, URI::class, URL::class,
    Currency::class, Date::class, Locale::class
)
private val sqlTextTypes = setOf("java.sql.Date", "java.sql.Time", "java.sql.Timestamp")

/** Formatted types whose schema is a leaf `"object"` rather than a `"string"`/`"integer"`/`"number"` scalar. */
private val objectFormatTypes = setOf(
    Point::class, LineString::class, Polygon::class,
    FundamentalsPoint::class, FundamentalsLineString::class, FundamentalsPolygon::class
)

/**
 * Generates JSON schemas for Kotlin classes using reflection over their member properties.
 *
 * This is the single source of truth for schema generation shared by event type registration
 * ([io.cratis.chronicle.events.EventTypesService]) and read model registration
 * ([io.cratis.chronicle.readModels.ReadModelsService]). Generating both through one path keeps
 * property typing consistent and ensures that [Pii]-annotated properties and types always carry
 * the same compliance metadata to the kernel, regardless of which registration path produced
 * the schema.
 */
object JsonSchemaGenerator {

    /**
     * Generates a JSON schema string describing [cls]'s member properties.
     *
     * @param cls The class to generate a schema for.
     * @return The generated JSON schema, as a JSON string.
     */
    fun generate(cls: KClass<*>): String = generate(cls, markNullableProperties = false)

    /**
     * Generates an event registration schema. Kotlin nullability markers are left out when [markNullable] is false,
     * and property defaults are collected in [defaults] when it is given.
     */
    internal fun generateEventType(
        cls: KClass<*>,
        defaults: EventPropertyDefaults? = null,
        markNullable: Boolean = true
    ): String = generate(cls, markNullable && cls.java.isAnnotationPresent(Metadata::class.java), defaults)

    private class Generation(val markNullableProperties: Boolean, val defaults: EventPropertyDefaults?) {
        val visiting = mutableSetOf<KClass<*>>()

        fun <T : Any> at(segment: String, action: () -> T): T = defaults?.at(segment, action) ?: action()
    }

    private fun generate(cls: KClass<*>, markNullableProperties: Boolean, defaults: EventPropertyDefaults? = null): String {
        val schema = generateNode(cls, Generation(markNullableProperties, defaults))
        compensationOf(cls)?.let { schema[COMPENSATION_FOR_KEY] = it }
        return gson.toJson(schema)
    }

    /**
     * The key on an event type's schema holding the id of the event type it compensates for. The kernel
     * reads it to check a compensation is declared for the type of the event being compensated.
     */
    const val COMPENSATION_FOR_KEY = "compensationFor"

    /**
     * The id of the event type [cls] compensates for when it is annotated with [CompensationFor]. Only the
     * top-level type carries it - a nested object that happens to be annotated is not an event type.
     */
    private fun compensationOf(cls: KClass<*>): String? {
        val compensated = cls.findAnnotation<CompensationFor>()?.eventType ?: return null
        val compensatedType = compensated.findAnnotation<EventType>()
            ?: throw IllegalArgumentException(
                "'${cls.qualifiedName ?: cls.java.name}' is a @CompensationFor " +
                    "'${compensated.qualifiedName ?: compensated.java.name}', which is not an event type - " +
                    "annotate it with @EventType"
            )
        return compensatedType.id.ifEmpty { compensated.java.simpleName }
    }

    /** Builds the `{ "type": "object", "properties": {...} }` schema node for [cls]. */
    private fun generateNode(cls: KClass<*>, generation: Generation): MutableMap<String, Any> {
        // A read model or event can reference its own type recursively (e.g. a tree-shaped
        // structure). Without this guard, generating its schema would recurse forever.
        if (!generation.visiting.add(cls)) {
            generation.defaults?.rejectUnaddressableMembers(cls)
            return mutableMapOf("type" to "object")
        }
        try {
            val members = cls.memberProperties
            generation.defaults?.rejectUnboundConstructorDefaults(cls, members)
            val properties = members.associate { prop ->
                val token = prop.name.replace("~", "~0").replace("/", "~1")
                prop.name to generation.at("/properties/$token") {
                    propertySchema(prop, cls, generation).also { generation.defaults?.collect(cls, prop, it) }
                }
            }
            val schema = mutableMapOf<String, Any>("type" to "object", "properties" to properties)
            val pii = piiOf(cls)
            val encrypted = encryptedOf(cls)
            throwIfBothPiiAndEncrypted(cls.qualifiedName ?: cls.java.name, pii, encrypted)
            pii?.let { addComplianceMetadata(schema, complianceMetadata(it)) }
            encrypted?.let { addSecurityMetadata(schema, securityMetadata(it)) }
            return schema
        } finally {
            generation.visiting.remove(cls)
        }
    }

    /** Marks only member declarations whose omitted values already have no kernel type default. */
    private fun schemaForMember(type: KType, generation: Generation): MutableMap<String, Any> {
        val schema = schemaForType(type, generation)
        if (!generation.markNullableProperties || !type.isMarkedNullable) return schema
        if (schema.containsKey("format")) return schema

        when (schema["type"]) {
            "string", "array", "object" -> schema["format"] = "?"
        }
        return schema
    }

    /** Builds the schema for a single member property, including its compliance metadata when [Pii]-marked. */
    private fun propertySchema(prop: KProperty1<*, *>, cls: KClass<*>, generation: Generation): MutableMap<String, Any> {
        val schema = schemaForMember(prop.returnType, generation)
        val typeClass = prop.returnType.classifier as? KClass<*>
        // A property carries compliance metadata when any of these mark it PII, checked in order of
        // how specific the marker is to this exact property: directly on the property; on its
        // backing field (the `@field:Pii` use-site-target form); on the constructor parameter it was
        // built from (a Java record component, or a Kotlin property once `param` becomes the
        // annotation's resolved use-site target); on its declared type, when that type is itself a
        // value reused across many events/read models (e.g. an `Email` concept); or on the class that
        // declares this property, which marks every property that class has.
        val pii = piiOf(prop)
            ?: piiFieldFallback(prop)
            ?: piiConstructorParameterFallback(prop, cls)
            ?: piiOf(typeClass)
            ?: piiOf(cls)

        // Mirrors the pii resolution chain above exactly, through the same fallback paths, over the
        // completely separate @Encrypted annotation vocabulary.
        val encrypted = encryptedOf(prop)
            ?: encryptedFieldFallback(prop)
            ?: encryptedConstructorParameterFallback(prop, cls)
            ?: encryptedOf(typeClass)
            ?: encryptedOf(cls)

        throwIfBothPiiAndEncrypted(prop.name, pii, encrypted)
        pii?.let { addComplianceMetadata(schema, complianceMetadata(it)) }
        encrypted?.let { addSecurityMetadata(schema, securityMetadata(it)) }
        return schema
    }

    /** Maps a Kotlin [KType] to its JSON schema representation. */
    private fun schemaForType(type: KType, generation: Generation): MutableMap<String, Any> {
        val kClass = type.classifier as? KClass<*> ?: return foreignSchema(null, generation)

        // An explicit @JsonSchemaType declaration states what a type's own Gson TypeAdapter actually
        // produces. Reflection alone cannot introspect a custom adapter, so without this the schema
        // would describe the Kotlin shape while the wire carries something else entirely - and the
        // value would stop round-tripping through the sink. Checked before the concept branch so an
        // explicit declaration always wins over an inferred representation.
        kClass.findAnnotation<JsonSchemaType>()?.let { override ->
            if (override.type == kClass) throw SelfReferencingJsonSchemaType(kClass)
            generation.defaults?.rejectUnaddressable(type)
            return schemaForType(override.type.createType(), generation)
        }

        // A concept serializes as the value it wraps, so the schema has to describe that value
        // rather than the wrapper. Describing the wrapper would have the kernel expect an object
        // where a plain string arrives, and would change the schema of every event that adopted
        // a concept for a property it already had.
        if (kClass.isSubclassOf(ConceptAs::class)) {
            generation.defaults?.rejectUnaddressable(type)
            return conceptSchema(kClass, generation)
        }

        val format = TypeFormats.formatFor(kClass)

        // The format lookup has to be checked before isForeignType() below: every scalar format type
        // added for parity with the .NET client (UUID, Instant, BigDecimal, ByteArray, ...) lives
        // under java./kotlin. and would otherwise be swallowed by the generic foreign-type fallback
        // and lose its format, leaving the kernel unable to materialize it as a typed value.
        val schema: MutableMap<String, Any> = when {
            kClass == String::class -> mutableMapOf("type" to "string")
            kClass in integerTypes -> mutableMapOf("type" to "integer")
            kClass in numberTypes -> mutableMapOf("type" to "number")
            kClass == Boolean::class -> mutableMapOf("type" to "boolean")
            kClass.java.isEnum -> return enumSchema(kClass)
            kClass == Array::class || kClass.isSubclassOf(Collection::class) -> return arraySchema(type, generation)
            // A formatted type is a leaf, and its properties are deliberately left out. A geospatial
            // value serializes through its own GeoJSON adapter, so describing its Kotlin properties
            // would make the kernel flatten it into sub-properties and lose the coordinates. The
            // format alone tells the kernel what the value is.
            kClass in objectFormatTypes -> mutableMapOf("type" to "object")
            format != null -> mutableMapOf("type" to "string")
            isForeignType(kClass) -> {
                generation.defaults?.rejectUnaddressable(type)
                return foreignSchema(kClass, generation)
            }
            else -> {
                // The object schema reflects the class without substituting its type arguments.
                generation.defaults?.let { defaults ->
                    type.arguments.mapNotNull { it.type }.forEach(defaults::rejectUnaddressable)
                }
                return generateNode(kClass, generation)
            }
        }
        format?.let { schema["format"] = it }
        return schema
    }

    /**
     * Builds the schema for the value a concept wraps.
     *
     * The `ConceptAs<T>` supertype declares the scalar type that goes on the wire, regardless of
     * the implementation's property names. An unresolved value type falls back to a string.
     */
    private fun conceptSchema(kClass: KClass<*>, generation: Generation): MutableMap<String, Any> {
        val underlying = kClass.allSupertypes.firstOrNull { it.classifier == ConceptAs::class }
            ?.arguments?.firstOrNull()?.type
            ?: return mutableMapOf("type" to "string")
        return schemaForType(underlying, generation)
    }

    /**
     * Builds an `"integer"` schema carrying the enum's ordinal values, with `x-enumNames` alongside
     * as name metadata. The kernel validates numeric values; the client also reads names for compatibility.
     *
     * This mirrors the .NET client exactly: the `enum` array is the ordinal values a converter maps
     * to/from BSON, and `x-enumNames` is the auxiliary metadata that lets those same converters (and
     * anyone reading the schema by eye) recover the constant names. Kotlin enum constants have no
     * user-assignable underlying value the way a C# enum member does, so the ordinal position is the
     * only sensible stand-in for "the declared int value".
     */
    private fun enumSchema(kClass: KClass<*>): MutableMap<String, Any> {
        // javac and kotlinc emit enum fields in ordinal order. Reflect on those fields without
        // fetching their values: getEnumConstants would run the application's enum initializers.
        val names = kClass.java.declaredFields.filter { it.isEnumConstant }.map { it.name }
        return mutableMapOf(
            "type" to "integer",
            "enum" to names.indices.toList(),
            "x-enumNames" to names
        )
    }

    /** Builds an `"array"` schema whose `items` describe the collection's element type. */
    private fun arraySchema(type: KType, generation: Generation): MutableMap<String, Any> {
        val elementType = type.arguments.firstOrNull()?.type
        val itemSchema: MutableMap<String, Any> =
            if (elementType != null) generation.at("/items") { schemaForType(elementType, generation) }
            else mutableMapOf("type" to "object")
        val elementClass = elementType?.classifier as? KClass<*>
        val pii = piiOf(elementClass)
        val encrypted = encryptedOf(elementClass)
        throwIfBothPiiAndEncrypted(elementClass?.qualifiedName ?: elementClass?.java?.name ?: "array element", pii, encrypted)
        pii?.let { addComplianceMetadata(itemSchema, complianceMetadata(it)) }
        encrypted?.let { addSecurityMetadata(itemSchema, securityMetadata(it)) }
        return mutableMapOf("type" to "array", "items" to itemSchema)
    }

    private fun foreignSchema(type: KClass<*>?, generation: Generation): MutableMap<String, Any> =
        if (generation.defaults != null && type?.let(::writesText) != true) ForeignStringSchema()
        else mutableMapOf("type" to "string")

    private fun writesText(type: KClass<*>): Boolean =
        type in unformattedTextTypes || type.java.name in sqlTextTypes || InetAddress::class.java.isAssignableFrom(type.java)

    /**
     * Determines whether [kClass] is a foundational Kotlin/Java type (dates, UUIDs, collections'
     * own supertypes, etc.) that should be represented as a plain `"string"` leaf rather than
     * reflected into as a nested object.
     */
    private fun isForeignType(kClass: KClass<*>): Boolean {
        val qualifiedName = kClass.qualifiedName ?: return true
        return qualifiedName.startsWith("kotlin.") || qualifiedName.startsWith("java.")
    }

    /**
     * Adds [metadata] to [schema], descending into an object's `properties` so that the metadata
     * always lands on the leaves that actually hold a value.
     *
     * A compliance marker can be declared on something that is not a single value: a [Pii] on a
     * composite value-object type, or on a property whose type is such an object. Compliance is
     * applied per value, so leaving the marker on the container would make Chronicle store one
     * opaque ciphertext string where the schema still says `object`. Releasing that returns a
     * string, not an object, and the read model then fails to materialize. Pushing the metadata
     * down to every leaf keeps each value independently encrypted and preserves the document shape.
     *
     * An array-typed node is deliberately left as a container - coarse compliance on a whole
     * collection is handled separately by [arraySchema] adding metadata to the item schema, which
     * itself still descends into any object members the item schema has.
     */
    private fun addComplianceMetadata(schema: MutableMap<String, Any>, metadata: List<Map<String, String>>) {
        @Suppress("UNCHECKED_CAST")
        val properties = schema["properties"] as? Map<String, MutableMap<String, Any>>
        if (!properties.isNullOrEmpty()) {
            properties.values.forEach { addComplianceMetadata(it, metadata) }
            return
        }

        @Suppress("UNCHECKED_CAST")
        val compliance = schema.getOrPut("compliance") { mutableListOf<Map<String, String>>() } as MutableList<Map<String, String>>
        metadata.filter { entry -> !hasMetadataOfType(compliance, entry.getValue("metadataType")) }
            .forEach { compliance.add(it) }
    }

    /**
     * Whether [compliance] already carries an entry of [metadataType].
     *
     * A leaf can be reached by more than one marker - for example a [Pii] concept inside a value
     * object whose type is itself marked [Pii]. Recording the same metadata type twice adds nothing
     * and makes the generated schema noisier to read and to diff.
     */
    private fun hasMetadataOfType(compliance: List<Map<String, String>>, metadataType: String): Boolean =
        compliance.any { it["metadataType"] == metadataType }

    /** Reads the [Pii] annotation from a property or constructor parameter, when present. */
    private fun piiOf(element: KAnnotatedElement?): Pii? = element?.findAnnotation<Pii>()

    /**
     * Reads the [Pii] annotation from [cls], when present.
     *
     * Rejects [cls] when it is also an [EventSourceId]: the event source id is what the kernel uses
     * to look up the encryption key for every other PII value belonging to that source, so
     * encrypting the id itself would make its own key unfindable.
     */
    private fun piiOf(cls: KClass<*>?): Pii? {
        val pii = cls?.findAnnotation<Pii>() ?: return null
        if (cls.isSubclassOf(EventSourceId::class)) throw PiiNotSupportedOnEventSourceId(cls)
        return pii
    }

    /**
     * Falls back to reading [Pii] off the property's backing field.
     *
     * A `@Pii` on a primary constructor `val`/`var` is normally resolved onto the Kotlin property
     * itself, but this fallback keeps detection working for the `@field:Pii` use-site-target form,
     * and for a Java class whose field alone carries the annotation.
     */
    private fun piiFieldFallback(prop: KProperty1<*, *>): Pii? = prop.javaField?.getAnnotation(Pii::class.java)

    /**
     * Falls back to reading [Pii] off the constructor parameter [cls] built [prop] from.
     *
     * Once `@Pii` is applicable to a constructor parameter, Kotlin's default annotation
     * use-site-target resolution places it there in preference to the property or field - so a
     * plain `@Pii val email: String` on a primary constructor no longer resolves through [piiOf] or
     * [piiFieldFallback] and needs this fallback instead. It also covers a Java `record` component:
     * its canonical constructor parameter carries the annotation the same way a C# positional
     * record's constructor parameter does.
     */
    private fun piiConstructorParameterFallback(prop: KProperty1<*, *>, cls: KClass<*>): Pii? {
        cls.kotlinPrimaryConstructor()?.parameters
            ?.firstOrNull { it.name.equals(prop.name, ignoreCase = true) }
            ?.let { piiOf(it) }
            ?.let { return it }

        val constructor = cls.java.declaredConstructors.maxByOrNull { it.parameterCount } ?: return null
        return constructor.parameters
            .firstOrNull { it.name.equals(prop.name, ignoreCase = true) }
            ?.getAnnotation(Pii::class.java)
    }

    /**
     * The Kotlin primary constructor of [this], or `null` when there is no such thing to ask for.
     *
     * Asking Kotlin reflection for the primary constructor of a Java `record` whose components
     * include a primitive throws - it cannot name `double` as a classifier while it builds the
     * canonical constructor's descriptor. A Java class has no primary constructor in the Kotlin
     * sense anyway, and the plain Java reflection that follows reads its parameters perfectly well,
     * so the question is simply not worth asking of one.
     */
    private fun KClass<*>.kotlinPrimaryConstructor() =
        if (java.isAnnotationPresent(Metadata::class.java)) primaryConstructor else null

    /** Converts a resolved [Pii] annotation into the `compliance` schema extension the kernel expects. */
    private fun complianceMetadata(pii: Pii): List<Map<String, String>> =
        listOf(mapOf("metadataType" to "PII", "details" to pii.description))

    /**
     * Adds [metadata] to [schema] under the `security` schema key, descending into an object's
     * `properties` exactly as [addComplianceMetadata] does for `compliance` - see its remarks for
     * why metadata is pushed to leaves and why an array is left as a container. Written to a
     * separate key, a sibling of `compliance` rather than a shared one, so the kernel routes a
     * value into exactly one protection path.
     */
    private fun addSecurityMetadata(schema: MutableMap<String, Any>, metadata: List<Map<String, String>>) {
        @Suppress("UNCHECKED_CAST")
        val properties = schema["properties"] as? Map<String, MutableMap<String, Any>>
        if (!properties.isNullOrEmpty()) {
            properties.values.forEach { addSecurityMetadata(it, metadata) }
            return
        }

        @Suppress("UNCHECKED_CAST")
        val security = schema.getOrPut("security") { mutableListOf<Map<String, String>>() } as MutableList<Map<String, String>>
        metadata.filter { entry -> !hasMetadataOfType(security, entry.getValue("metadataType")) }
            .forEach { security.add(it) }
    }

    /** Reads the [Encrypted] annotation from a property or constructor parameter, when present. */
    private fun encryptedOf(element: KAnnotatedElement?): Encrypted? = element?.findAnnotation<Encrypted>()

    /**
     * Reads the [Encrypted] annotation from [cls], when present.
     *
     * Rejects [cls] when it is also an [EventSourceId]: the event source id is what the kernel uses
     * to look up the encryption key for every other value belonging to that source, so encrypting
     * the id itself would make its own key unfindable.
     */
    private fun encryptedOf(cls: KClass<*>?): Encrypted? {
        val encrypted = cls?.findAnnotation<Encrypted>() ?: return null
        if (cls.isSubclassOf(EventSourceId::class)) throw EncryptedNotSupportedOnEventSourceId(cls)
        return encrypted
    }

    /**
     * Falls back to reading [Encrypted] off the property's backing field - mirrors [piiFieldFallback]
     * for the same reason, over the [Encrypted] annotation vocabulary.
     */
    private fun encryptedFieldFallback(prop: KProperty1<*, *>): Encrypted? = prop.javaField?.getAnnotation(Encrypted::class.java)

    /**
     * Falls back to reading [Encrypted] off the constructor parameter [cls] built [prop] from -
     * mirrors [piiConstructorParameterFallback] for the same reason, over the [Encrypted] annotation
     * vocabulary.
     */
    private fun encryptedConstructorParameterFallback(prop: KProperty1<*, *>, cls: KClass<*>): Encrypted? {
        cls.kotlinPrimaryConstructor()?.parameters
            ?.firstOrNull { it.name.equals(prop.name, ignoreCase = true) }
            ?.let { encryptedOf(it) }
            ?.let { return it }

        val constructor = cls.java.declaredConstructors.maxByOrNull { it.parameterCount } ?: return null
        return constructor.parameters
            .firstOrNull { it.name.equals(prop.name, ignoreCase = true) }
            ?.getAnnotation(Encrypted::class.java)
    }

    /** Converts a resolved [Encrypted] annotation into the `security` schema extension the kernel expects. */
    private fun securityMetadata(encrypted: Encrypted): List<Map<String, String>> =
        listOf(mapOf("metadataType" to metadataTypeFor(encrypted.scope), "details" to encrypted.description))

    /** Maps an [EncryptionScope] to the metadata type string the kernel's value handlers dispatch on. */
    private fun metadataTypeFor(scope: EncryptionScope): String = when (scope) {
        EncryptionScope.Subject -> "EncryptedSubject"
        EncryptionScope.Namespace -> "EncryptedNamespace"
        EncryptionScope.Global -> "EncryptedGlobal"
    }

    /**
     * Rejects a property or type that resolved both [Pii] and [Encrypted] metadata.
     *
     * This is not merely redundant - it corrupts the value. The kernel applies every matching
     * handler for a property in sequence, so a value marked both ways is encrypted first under the
     * PII key and then again under the Encrypted key; releasing it decrypts with the wrong key
     * against ciphertext, which fails loudly rather than returning a wrong value.
     */
    private fun throwIfBothPiiAndEncrypted(name: String, pii: Pii?, encrypted: Encrypted?) {
        if (pii != null && encrypted != null) throw PiiAndEncryptedCombinedNotSupported(name)
    }
}
