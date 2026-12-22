---
title: Event Evolution
description: Find the shared guide to evolving event types with generations and migrations, with Kotlin and Java tabs showing how to version events in the JVM client.
sharedTopicBridge: true
---

Event schema evolution and migrations are shared Chronicle behavior. The
shared docs own the migration model and client-tabbed examples.

With Chronicle 19.268.0 or later, you can add a nullable Kotlin text, list, or
object property to an already registered generation. Use a new generation to
add a non-null property of one of these types. The Kotlin client does not send
property defaults.

The client records nullability on Kotlin event properties, including members
of nested objects and of objects inside lists. It does not record whether a
list item or map value itself can be null. The current schema also does not
describe map values, so it cannot record nullability for their members.
Java event schemas do not change: Java types do not carry Kotlin nullability.

Chronicle 19.226.1 or later accepts the nullable marker `?` for an already
registered property. Older kernels reject it as a schema change.

- [Understanding event evolution](/chronicle/understanding-event-evolution/)
- [Event type migrations concept](/chronicle/concepts/event-type-migrations/)
- [Migrations](/chronicle/migrations/)
- [Kotlin and Java client setup](../get-started/)
