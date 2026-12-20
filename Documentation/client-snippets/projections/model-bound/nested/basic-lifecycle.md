```kotlin title="Nested object lifecycle"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Nested
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@ReadModel
@FromEvent(CommandSet::class)
data class SliceWithNestedCommandBasic(
    val name: String = "",

    @Nested
    val command: CommandItemNestedBasic? = null
)

@FromEvent(CommandSet::class)
@ClearWith(CommandCleared::class)
data class CommandItemNestedBasic(
    val name: String = "",
    val schema: String = ""
)
```
