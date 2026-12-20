```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;

import java.util.List;

@EventType
record OrderPlaced(String orderId) {}

@EventType
record OrderShipped(String orderId) {}

@EventType
record OrderCancelled(String orderId) {}

@EventType
record RefundIssued(String orderId, double amount) {}

@EventType
record OrderArchived(String orderId) {}

@Reactor
class EventProcessingSignaturesReactor {
    // (event) - no metadata needed, no side effect
    void placed(OrderPlaced event) {
    }

    // (event, context) - no side effect
    void shipped(OrderShipped event, EventContext context) {
    }

    // (event) - returns a single side-effect event
    OrderArchived cancelled(OrderCancelled event) {
        return new OrderArchived(event.orderId());
    }

    // (event, context) - returns a list of side-effect events
    List<Object> refundIssued(RefundIssued event, EventContext context) {
        return List.of(new OrderArchived(event.orderId()));
    }
}
```
