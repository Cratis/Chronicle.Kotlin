```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetFromContext
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class OrderPlaced(val customerName: String)

@ReadModel
@FromEvent(OrderPlaced::class)
data class AuditedOrder(
    @SetFrom("customerName", OrderPlaced::class)
    val customerName: String = "",

    @SetFromContext(OrderPlaced::class, contextProperty = "occurred")
    val orderedAt: String = ""
)
```
