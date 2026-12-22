```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;
import io.cratis.chronicle.observation.Replay;

@EventType
record OrderPlaced(String orderId) {}

@Reactor
class ReplayAwareOrderReactor {
    void sendConfirmation(OrderPlaced event) {
        // Runs as the event happens.
    }

    @Replay
    void rebuildProjectionCache(OrderPlaced event) {
        // Runs instead of sendConfirmation while the observer is replaying.
    }
}
```
