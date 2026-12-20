```kotlin title="Multiple nested events"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandRenamed(val newName: String)

@EventType
data class CommandSchemaUpdated(val updatedSchema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

data class SliceForNestedUpdates(
    val name: String = "",
    val command: CommandItemForNestedUpdates? = null
)

data class CommandItemForNestedUpdates(
    val name: String = "",
    val schema: String = ""
)

class SliceProjectionForNestedUpdates : IProjectionFor<SliceForNestedUpdates> {
    override fun define(builder: IProjectionBuilderFor<SliceForNestedUpdates>) {
        builder
            .from(SliceCreated::class)
            .nested(SliceForNestedUpdates::command, CommandItemForNestedUpdates::class) { nested ->
                nested
                    .from(CommandSet::class)
                    .from(CommandRenamed::class) {
                        it.set(CommandItemForNestedUpdates::name).toProperty("newName")
                    }
                    .from(CommandSchemaUpdated::class) {
                        it.set(CommandItemForNestedUpdates::schema).toProperty("updatedSchema")
                    }
                    .clearWith(CommandCleared::class)
            }
    }
}
```
