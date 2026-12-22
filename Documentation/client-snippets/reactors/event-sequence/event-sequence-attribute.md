```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.EventSequence
import io.cratis.chronicle.observation.Reactor

@EventType
data class OrderDelivered(val orderId: String)

@Reactor
@EventSequence("outbox")
class ReactorsEventSequenceDeliveryNotifications {
    fun delivered(event: OrderDelivered) {
        // Observed from the "outbox" sequence, without giving up the conventional identifier.
    }
}
```
