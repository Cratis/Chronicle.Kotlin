```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Nested
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
class CommandCleared

@ReadModel
@FromEvent(SliceCreated::class)
data class NodSlice(
    val name: String = "",

    @Nested
    val command: NodCommandItem? = null
)

@FromEvent(CommandSet::class)
@ClearWith(CommandCleared::class)
data class NodCommandItem(
    val name: String = "",
    val schema: String = ""
)
```
