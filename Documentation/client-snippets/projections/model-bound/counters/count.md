```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.Count
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@EventType
class OrderPlaced

@EventType
class OrderCancelled

@ReadModel
@FromEvent(OrderPlaced::class)
@FromEvent(OrderCancelled::class)
data class MbCountersEventMetrics(
    @Count(OrderPlaced::class)
    val totalOrders: Int = 0,

    @Count(OrderCancelled::class)
    val cancelledOrders: Int = 0
)
```
