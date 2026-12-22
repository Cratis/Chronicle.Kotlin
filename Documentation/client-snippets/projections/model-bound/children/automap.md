```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class LineItemAdded(
    val itemId: String,
    val productName: String,
    val quantity: Int,
    val price: Double
)

@ReadModel
@FromEvent(LineItemAdded::class)
data class MbChildrenAutoMapOrder(
    @ChildrenFrom(LineItemAdded::class, key = "itemId", identifiedBy = "itemId")
    val items: List<MbChildrenAutoMapLineItem> = emptyList()
)

data class MbChildrenAutoMapLineItem(
    val itemId: String = "",
    val productName: String = "",  // Automatically mapped from LineItemAdded.productName
    val quantity: Int = 0,          // Automatically mapped from LineItemAdded.quantity
    val price: Double = 0.0         // Automatically mapped from LineItemAdded.price
)
```
