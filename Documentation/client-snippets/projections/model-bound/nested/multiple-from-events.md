```kotlin title="Update a nested object from multiple events"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandRenamed(val name: String)

@EventType
data class CommandSchemaUpdated(val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@FromEvent(CommandSet::class)
@FromEvent(CommandRenamed::class)
@FromEvent(CommandSchemaUpdated::class)
@ClearWith(CommandCleared::class)
data class CommandItemNestedMultipleFrom(
    val name: String = "",
    val schema: String = ""
)
```
