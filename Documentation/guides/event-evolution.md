---
title: Event Evolution
description: Find the shared guide to evolving event types with generations and migrations, with Kotlin and Java tabs showing how to version events in the JVM client.
sharedTopicBridge: true
---

Event schema evolution and migrations are shared Chronicle behavior. The
shared docs own the migration model and client-tabbed examples.

You can add a nullable Kotlin property to an already registered generation,
unless the event store is configured to refuse additions. To add a non-null
text, list, or object property, declare a default or use a new generation.

The client records nullability on Kotlin event properties, including members
of nested objects and of objects inside lists. It does not record whether a
list item or map value itself can be null. The current schema also does not
describe map values, so it cannot record nullability for their members.
The nullability marker does not change Java event schemas: Java types do not
carry Kotlin nullability.

Chronicle 19.226.1 or later accepts the nullable marker `?` for an already
registered property. Older kernels can reject it as a schema change, also for
event types you did not change.

## Null values are stored as null

Earlier versions of the Kotlin client did not record nullability. The kernel
then stored a null number as `0`, a null `Boolean` as `false`, and a null enum
as its first member. With the marker, the value stays null. Events that are
already stored keep the value they have, so a read model can contain both.

This also changes unique constraints that include such a property. A null value
no longer takes part in the claimed value, where it used to count as `0` or
`false`. A value claimed before the upgrade therefore does not block the same
value with a null after it. Check these constraints before you upgrade.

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
