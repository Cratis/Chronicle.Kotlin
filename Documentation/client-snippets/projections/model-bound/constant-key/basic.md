```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel
import java.time.Instant

@EventType
data class MbConstantKeyOrderPlaced(val customerName: String, val placedAt: Instant)

@ReadModel
@FromEvent(eventType = MbConstantKeyOrderPlaced::class, key = "\$value(global)")
data class MbConstantKeyGlobalOrderSummary(
    @SetFrom(propertyPath = "customerName", eventType = MbConstantKeyOrderPlaced::class)
    val lastCustomer: String,
    @SetFrom(propertyPath = "placedAt", eventType = MbConstantKeyOrderPlaced::class)
    val lastOrderDate: Instant
)
```
