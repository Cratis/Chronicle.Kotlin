```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;

@EventType
record OrderShipped(String orderId) {}

@Reactor(id = "shipping-notifications", eventSequence = "outbox")
class ReactorsEventSequenceShippingNotifications {
    void shipped(OrderShipped event) {
        // Observed from the "outbox" sequence rather than the default event log.
    }
}
```
