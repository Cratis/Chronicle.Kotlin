```kotlin title="Explicit mappings on a nested type"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom

@EventType
data class CommandSet(val commandName: String, val jsonSchema: String)

@EventType
data class CommandSchemaUpdated(val updatedSchema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@FromEvent(CommandSet::class)
@FromEvent(CommandSchemaUpdated::class)
@ClearWith(CommandCleared::class)
data class CommandItemNestedExplicit(
    @SetFrom("commandName", CommandSet::class)
    val name: String = "",

    @SetFrom("jsonSchema", CommandSet::class)
    @SetFrom("updatedSchema", CommandSchemaUpdated::class)
    val schema: String = ""
)
```
