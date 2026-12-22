---
title: Event Evolution
description: Find the shared guide to evolving event types with generations and migrations, with Kotlin and Java tabs showing how to version events in the JVM client.
sharedTopicBridge: true
---

Event schema evolution and migrations are shared Chronicle behavior. The
shared docs own the migration model and client-tabbed examples.

You can add a nullable Kotlin property to an already registered generation,
unless the event store is configured to refuse additions. From Chronicle
19.268.0, an added text, list, or object property must be nullable. Text
includes UUIDs, dates, and maps, which the schema describes as strings. Use a
new generation to add a non-null property of one of these types. The Kotlin
client does not send property defaults.

The client records nullability on Kotlin event properties, including members
of nested objects and of objects inside lists. It does not record whether a
list item or map value itself can be null. The current schema also does not
describe map values, so it cannot record nullability for their members.
Java event schemas do not change: Java types do not carry Kotlin nullability.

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

## See also

- [Understanding event evolution](/chronicle/understanding-event-evolution/)
- [Event type migrations concept](/chronicle/concepts/event-type-migrations/)
- [Migrations](/chronicle/migrations/)
- [Kotlin and Java client setup](../get-started/)
