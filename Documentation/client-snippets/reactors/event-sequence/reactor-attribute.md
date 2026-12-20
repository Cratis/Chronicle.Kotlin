```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class OrderShipped(val orderId: String)

@Reactor(id = "shipping-notifications", eventSequence = "outbox")
class ReactorsEventSequenceShippingNotifications {
    fun shipped(event: OrderShipped) {
        // Observed from the "outbox" sequence rather than the default event log.
    }
}
```
