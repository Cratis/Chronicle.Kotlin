```kotlin title="Specific context vs every event"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.FromEvery
import io.cratis.chronicle.projections.SetFromContext
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class OrderPlaced(val customerName: String)

@EventType
data class OrderShipped(val trackingNumber: String)

@ReadModel
@FromEvent(OrderPlaced::class)
@FromEvent(OrderShipped::class)
data class OrderLifecycle(
    @SetFromContext(OrderPlaced::class, contextProperty = "occurred")
    val placedAt: String = "",

    @SetFromContext(OrderShipped::class, contextProperty = "occurred")
    val shippedAt: String? = null,

    @FromEvery(contextProperty = "occurred")
    val lastModified: String = ""
)
```
