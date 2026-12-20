```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.NoAutoMap
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class OrderPlaced(val orderId: String)

@EventType
data class LineItemAdded(
    val itemId: String,
    val productName: String,
    val quantity: Int,
    val price: Double
)

@ReadModel
@FromEvent(OrderPlaced::class)
data class MbChildrenNoAutoMapOrder(
    @ChildrenFrom(LineItemAdded::class, key = "itemId")
    val items: List<MbChildrenNoAutoMapLineItem> = emptyList()
)

// Now you must use @SetFrom for each property
@NoAutoMap
data class MbChildrenNoAutoMapLineItem(
    @SetFrom("productName", LineItemAdded::class)
    val productName: String = "",

    @SetFrom("quantity", LineItemAdded::class)
    val quantity: Int = 0,

    @SetFrom("price", LineItemAdded::class)
    val price: Double = 0.0
)
```
