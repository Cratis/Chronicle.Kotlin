```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class OrderPlaced(val orderId: String)

@EventType
data class OrderShipped(val orderId: String)

@EventType
data class OrderCancelled(val orderId: String)

@EventType
data class RefundIssued(val orderId: String, val amount: Double)

@EventType
data class OrderArchived(val orderId: String)

@Reactor
class EventProcessingSignaturesReactor {
    // (event) - no metadata needed, no side effect
    fun placed(event: OrderPlaced) {
    }

    // (event, context) - suspend, no side effect
    suspend fun shipped(event: OrderShipped, context: EventContext) {
    }

    // (event) - returns a single side-effect event
    fun cancelled(event: OrderCancelled) =
        OrderArchived(event.orderId)

    // (event, context) - suspend, returns a list of side-effect events
    suspend fun refundIssued(
        event: RefundIssued,
        context: EventContext
    ): List<Any> = listOf(OrderArchived(event.orderId))
}
```
