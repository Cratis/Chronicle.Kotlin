```kotlin title="Complete nested object projection"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Nested
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(
    val commandId: String,
    val name: String,
    val schema: String,
    val rules: String,
    val stateSchema: String
)

@EventType
data class CommandRenamed(val commandId: String, val name: String)

@EventType
data class CommandDefinitionUpdated(
    val commandId: String,
    val schema: String,
    val rules: String,
    val stateSchema: String
)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@ReadModel
@FromEvent(SliceCreated::class)
data class SliceNestedComplete(
    val name: String = "",

    @Nested
    val command: CommandItemNestedComplete? = null
)

@FromEvent(CommandSet::class)
@FromEvent(CommandRenamed::class)
@FromEvent(CommandDefinitionUpdated::class)
@ClearWith(CommandCleared::class)
data class CommandItemNestedComplete(
    @SetFrom("commandId", CommandSet::class)
    val id: String = "",

    @SetFrom("name", CommandSet::class)
    @SetFrom("name", CommandRenamed::class)
    val name: String = "",

    @SetFrom("schema", CommandSet::class)
    @SetFrom("schema", CommandDefinitionUpdated::class)
    val schema: String = "",

    @SetFrom("rules", CommandSet::class)
    @SetFrom("rules", CommandDefinitionUpdated::class)
    val rules: String = "",

    @SetFrom("stateSchema", CommandSet::class)
    @SetFrom("stateSchema", CommandDefinitionUpdated::class)
    val stateSchema: String = ""
)
```
