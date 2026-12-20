```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.OnceOnly;
import io.cratis.chronicle.observation.Reactor;

@EventType
record OrderPlaced(String orderId) {}

@Reactor
class OnceOnlyOrderReactor {
    @OnceOnly
    void sendNotification(OrderPlaced event) {
        // Runs on normal delivery, skipped during replay; keep the side effect idempotent because delivery can be retried.
    }
}
```
