```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.EventSequence;
import io.cratis.chronicle.observation.Reactor;

@EventType
record OrderDelivered(String orderId) {}

@Reactor
@EventSequence("outbox")
class ReactorsEventSequenceDeliveryNotifications {
    void delivered(OrderDelivered event) {
        // Observed from the "outbox" sequence, without giving up the conventional identifier.
    }
}
```
