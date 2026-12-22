```kotlin title="Nested object projection"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

data class SliceForNestedBasic(
    val name: String = "",
    val command: CommandItemForNestedBasic? = null
)

data class CommandItemForNestedBasic(
    val name: String = "",
    val schema: String = ""
)

class SliceProjectionForNestedBasic : IProjectionFor<SliceForNestedBasic> {
    override fun define(builder: IProjectionBuilderFor<SliceForNestedBasic>) {
        builder
            .from(SliceCreated::class)
            .nested(SliceForNestedBasic::command, CommandItemForNestedBasic::class) { nested ->
                nested
                    .from(CommandSet::class)
                    .clearWith(CommandCleared::class)
            }
    }
}
```
