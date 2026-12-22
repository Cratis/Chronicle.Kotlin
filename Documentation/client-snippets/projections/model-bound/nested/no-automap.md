```kotlin title="Disable AutoMap on a nested type"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.NoAutoMap
import io.cratis.chronicle.projections.SetFrom

@EventType
data class CommandSet(val commandName: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@FromEvent(CommandSet::class)
@ClearWith(CommandCleared::class)
@NoAutoMap
data class CommandItemNestedNoAutoMap(
    @SetFrom("commandName", CommandSet::class)
    val name: String = "",

    @SetFrom("schema", CommandSet::class)
    val schema: String = ""
)
```
