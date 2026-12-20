```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reducer;
import io.cratis.chronicle.readModels.ReadModel;

import java.time.Instant;
import java.util.UUID;

@EventType
record OrderCreated(UUID orderId) {}

@EventType
record OrderPaid(UUID orderId) {}

@EventType
record OrderShipped(UUID orderId) {}

@EventType
record OrderDelivered(UUID orderId) {}

@EventType
record OrderCancelled(UUID orderId) {}

@ReadModel
record EventProcessingOrderStatus(String state, Instant lastUpdated) {
    EventProcessingOrderStatus() {
        this("", Instant.EPOCH);
    }
}

@Reducer
class EventProcessingOrderStatusReducer {
    EventProcessingOrderStatus created(OrderCreated event, EventProcessingOrderStatus current, EventContext context) {
        return new EventProcessingOrderStatus("Created", context.getOccurred());
    }

    EventProcessingOrderStatus paid(OrderPaid event, EventProcessingOrderStatus current, EventContext context) {
        return new EventProcessingOrderStatus("Paid", context.getOccurred());
    }

    EventProcessingOrderStatus shipped(OrderShipped event, EventProcessingOrderStatus current, EventContext context) {
        return new EventProcessingOrderStatus("Shipped", context.getOccurred());
    }

    EventProcessingOrderStatus delivered(OrderDelivered event, EventProcessingOrderStatus current, EventContext context) {
        return new EventProcessingOrderStatus("Delivered", context.getOccurred());
    }

    EventProcessingOrderStatus cancelled(OrderCancelled event, EventProcessingOrderStatus current, EventContext context) {
        return new EventProcessingOrderStatus("Cancelled", context.getOccurred());
    }
}
```
