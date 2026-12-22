```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

// Events
@EventType
data class OrderCreated(val customerName: String)

@EventType
data class LineItemAdded(
    val itemId: String,
    val productName: String,
    val initialQuantity: Int,
    val unitPrice: Double
)

@EventType
data class QuantityAdjusted(val itemId: String, val newQuantity: Int)

@EventType
data class LineItemRemoved(val itemId: String)

// Read Models
@ReadModel
@FromEvent(OrderCreated::class)
data class MbChildrenFullOrder(
    @SetFrom("customerName", OrderCreated::class)
    val customer: String = "",

    @ChildrenFrom(LineItemAdded::class, key = "itemId", identifiedBy = "itemId")
    @ChildrenFrom(QuantityAdjusted::class, key = "itemId", identifiedBy = "itemId")
    @RemovedWith(LineItemRemoved::class, key = "itemId")
    val lines: List<MbChildrenFullOrderLine> = emptyList()
)

data class MbChildrenFullOrderLine(
    val itemId: String = "",

    @SetFrom("productName", LineItemAdded::class)
    val product: String = "",

    @SetFrom("initialQuantity", LineItemAdded::class)
    @SetFrom("newQuantity", QuantityAdjusted::class)
    val quantity: Int = 0,

    @SetFrom("unitPrice", LineItemAdded::class)
    val unitPrice: Double = 0.0
)
```
