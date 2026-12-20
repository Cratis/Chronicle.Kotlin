```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class LineItemAdded(val itemId: String, val description: String)

@EventType
data class LineItemRemoved(val itemId: String)

@ReadModel
@FromEvent(LineItemAdded::class)
data class MbChildrenRemovalPropertyOrder(
    @ChildrenFrom(LineItemAdded::class, key = "itemId", identifiedBy = "itemId")
    @RemovedWith(LineItemRemoved::class, key = "itemId")
    val lines: List<MbChildrenRemovalPropertyOrderLine> = emptyList()
)

data class MbChildrenRemovalPropertyOrderLine(
    val itemId: String = "",

    @SetFrom("description", LineItemAdded::class)
    val description: String = ""
)
```
