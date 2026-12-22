```kotlin title="Clear a nested object"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@FromEvent(CommandSet::class)
@ClearWith(CommandCleared::class)
data class CommandItemNestedClear(
    val name: String = "",
    val schema: String = ""
)
```
