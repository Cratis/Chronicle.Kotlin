```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.OnceOnly
import io.cratis.chronicle.observation.Reactor

@EventType
data class OrderPlaced(val orderId: String)

@Reactor
class OnceOnlyOrderReactor {
    @OnceOnly
    fun sendNotification(event: OrderPlaced) {
        // Runs on normal delivery, skipped during replay; keep the side effect idempotent because delivery can be retried.
    }
}
```
