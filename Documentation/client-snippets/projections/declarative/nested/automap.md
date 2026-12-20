```kotlin title="AutoMap in a nested scope"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandUpdated(val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

data class SliceForNestedAutoMap(
    val name: String = "",
    val command: CommandItemForNestedAutoMap? = null
)

data class CommandItemForNestedAutoMap(
    val name: String = "",
    val schema: String = ""
)

class SliceProjectionForNestedAutoMap : IProjectionFor<SliceForNestedAutoMap> {
    override fun define(builder: IProjectionBuilderFor<SliceForNestedAutoMap>) {
        builder
            .from(SliceCreated::class)
            .nested(SliceForNestedAutoMap::command, CommandItemForNestedAutoMap::class) { nested ->
                nested
                    .from(CommandSet::class)
                    .from(CommandUpdated::class)
                    .clearWith(CommandCleared::class)
            }
    }
}
```
