---
title: Event Evolution
description: Find the shared guide to evolving event types with generations and migrations, with Kotlin and Java tabs showing how to version events in the JVM client.
sharedTopicBridge: true
---

Event schema evolution and migrations are shared Chronicle behavior. The
shared docs own the migration model and client-tabbed examples.

## Evolve a Kotlin event

The Kotlin client marks a nullable text, list, or object property with `?`
when the schema has no other format. Java schemas are unchanged. The marker
applies to properties, including nested members, but not to list items or
map values. Chronicle 19.226.1 is the minimum kernel version that accepts
adding this marker to an already registered property.

If the connection moves to an older kernel after the client builds a registration
with the marker but before it sends it, that registration can be refused. The
client registers its event types again on the next connection.

With `skipKeepAlive=true`, the client reads the kernel version only once. If gRPC
then reconnects to an older kernel on its own, a later registration can still
carry the marker and be refused. The client does not retry it automatically.

An omitted property is unchanged. The client's default serializer omits
null-valued properties. A caller that sends explicit JSON `null` for a marked
property can now append it where the kernel previously rejected it. From
Chronicle 19.268.0, the stored event also keeps the explicit null key. The
kernel retains the marker on re-registration, so rolling back the client alone
does not undo that change. A null text value does not claim a unique value. Omitted
numbers and booleans can still be stored as `0` and `false`, and their unique
constraint behavior is unchanged.

With schema evolution enabled, you can add a marked property to an existing
generation. To add a formatted nullable property such as a date or UUID, or to
declare a newly added enum as nullable, use a new generation or a
[default](#defaults-for-added-properties).

## Defaults for added properties

Starting with Chronicle `TODO-KERNEL-7075`, use `@PropertyDefault` to supply
JSON for a property you add to an existing generation. The kernel records
the default when it accepts the addition and fills it in when it reads an older
event that lacks the property. It does not use the default on the first
registration of a generation. To change a recorded default, use a new generation.

The annotation takes JSON text. Write `"12.5"` for a number and `"\"NOK\""`
for a string. The client sends the text as written, but the kernel may round a
`BigDecimal` default with more digits than a `Double` can represent. Maps and
other types that the schema describes as strings but the client does not write
as strings are excluded. Use a nullable property or a new generation for these
types. To allow a missing value, use a nullable property instead of a `null`
default.

In Kotlin, annotate a property or its primary constructor parameter. In Java,
annotate the field or record component, not a constructor parameter. Do not put
personal data or secrets in the annotation; the kernel does not accept defaults
for in-place additions marked `@Pii` or `@Encrypted`.

<!-- validate: declarations -->
```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.PropertyDefault

@EventType
data class ProductUpdated(
    val name: String,
    @PropertyDefault("12.5") val price: Double,
    @PropertyDefault("\"NOK\"") val currency: String
)
```

<!-- validate: declarations -->
```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.PropertyDefault;

@EventType
public record ProductUpdated(
    String name,
    @PropertyDefault("12.5") double price,
    @PropertyDefault("\"NOK\"") String currency) {}
```

## See also

- [Understanding event evolution](/chronicle/understanding-event-evolution/)
- [Event type migrations concept](/chronicle/concepts/event-type-migrations/)
- [Migrations](/chronicle/migrations/)
- [Kotlin and Java client setup](../get-started/)
