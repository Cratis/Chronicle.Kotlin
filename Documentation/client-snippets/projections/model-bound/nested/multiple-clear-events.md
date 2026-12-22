```kotlin title="Clear a nested object from multiple events"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@EventType
data class SliceArchived(val placeholder: Boolean = true)

@FromEvent(CommandSet::class)
@ClearWith(CommandCleared::class)
@ClearWith(SliceArchived::class)
data class CommandItemNestedMultipleClear(
    val name: String = "",
    val schema: String = ""
)
```
