```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
class CommandCleared

data class NodDeclarativeSlice(
    val name: String = "",
    val command: NodDeclarativeCommandItem? = null
)

data class NodDeclarativeCommandItem(
    val name: String = "",
    val schema: String = ""
)

class NodDeclarativeSliceProjection : IProjectionFor<NodDeclarativeSlice> {
    override fun define(builder: IProjectionBuilderFor<NodDeclarativeSlice>) {
        builder
            .from(SliceCreated::class)
            .nested(NodDeclarativeSlice::command, NodDeclarativeCommandItem::class) { nested ->
                nested
                    .from(CommandSet::class)
                    .clearWith(CommandCleared::class)
            }
    }
}
```
