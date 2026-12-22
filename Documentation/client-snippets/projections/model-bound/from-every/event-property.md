```kotlin title="Read a shared event property from every event"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.FromEvery
import io.cratis.chronicle.readModels.ReadModel

enum class OrderStateFromEvery {
    New,
    Confirmed,
    Shipped
}

@EventType
data class OrderConfirmed(val status: OrderStateFromEvery)

@EventType
data class OrderShipped(val status: OrderStateFromEvery)

@ReadModel
@FromEvent(OrderConfirmed::class)
@FromEvent(OrderShipped::class)
data class OrderStatusFromEvery(
    @FromEvery(property = "status")
    val currentStatus: OrderStateFromEvery = OrderStateFromEvery.New
)
```
