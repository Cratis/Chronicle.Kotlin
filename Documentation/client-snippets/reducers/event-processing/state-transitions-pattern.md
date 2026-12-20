```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.ReadModel
import java.time.Instant
import java.util.UUID

@EventType
data class OrderCreated(val orderId: UUID)

@EventType
data class OrderPaid(val orderId: UUID)

@EventType
data class OrderShipped(val orderId: UUID)

@EventType
data class OrderDelivered(val orderId: UUID)

@EventType
data class OrderCancelled(val orderId: UUID)

@ReadModel
data class EventProcessingOrderStatus(val state: String = "", val lastUpdated: Instant = Instant.EPOCH)

@Reducer
class EventProcessingOrderStatusReducer {
    fun created(event: OrderCreated, current: EventProcessingOrderStatus?, context: EventContext) =
        EventProcessingOrderStatus("Created", context.occurred)

    fun paid(event: OrderPaid, current: EventProcessingOrderStatus?, context: EventContext) =
        EventProcessingOrderStatus("Paid", context.occurred)

    fun shipped(event: OrderShipped, current: EventProcessingOrderStatus?, context: EventContext) =
        EventProcessingOrderStatus("Shipped", context.occurred)

    fun delivered(event: OrderDelivered, current: EventProcessingOrderStatus?, context: EventContext) =
        EventProcessingOrderStatus("Delivered", context.occurred)

    fun cancelled(event: OrderCancelled, current: EventProcessingOrderStatus?, context: EventContext) =
        EventProcessingOrderStatus("Cancelled", context.occurred)
}
```
