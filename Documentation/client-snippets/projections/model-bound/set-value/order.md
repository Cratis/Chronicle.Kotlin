```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetValue
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class OrderPlaced(val customerName: String)

@EventType
data class OrderCanceled(val placeholder: Boolean = true)

@ReadModel
@FromEvent(OrderPlaced::class)
@FromEvent(OrderCanceled::class)
data class MbSetValueOrder(
    @SetFrom("customerName", OrderPlaced::class)
    val customerName: String = "",

    @SetValue(OrderPlaced::class, value = "active")
    @SetValue(OrderCanceled::class, value = "canceled")
    val status: String = ""
)
```
