```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel
import java.time.Instant

@EventType
data class OrderPlaced(val customerName: String, val placedAt: Instant)

@ReadModel
@FromEvent(eventType = OrderPlaced::class, key = "\$value(global)")
data class MbConstantKeyGlobalOrderSummary(
    @SetFrom(propertyPath = "customerName", eventType = OrderPlaced::class)
    val lastCustomer: String,
    @SetFrom(propertyPath = "placedAt", eventType = OrderPlaced::class)
    val lastOrderDate: Instant
)
```
