```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;
import io.cratis.chronicle.projections.Projection;
import io.cratis.chronicle.readModels.Passive;

import java.time.Instant;

@EventType
record OrderReceived(String orderId) {}

@EventType
record OrderProcessingStarted(String orderId) {}

@EventType
record OrderCompleted(String orderId) {}

@Passive
record DecNotRewindableOrderStatus(String status, Instant lastUpdatedAt) {}

@Projection(eventSequence = "order-processing")
class DecNotRewindableRealTimeOrderStatusProjection implements IProjectionFor<DecNotRewindableOrderStatus> {
    @Override
    public void define(IProjectionBuilderFor<DecNotRewindableOrderStatus> builder) {
        builder
            .notRewindable()
            .fromEvery(every -> {
                every.set("lastUpdatedAt").toEventContextProperty("occurred");
            })
            .from(OrderReceived.class, received -> received.set("status").toValue("RECEIVED"))
            .from(OrderProcessingStarted.class, processing -> processing.set("status").toValue("PROCESSING"))
            .from(OrderCompleted.class, completed -> completed.set("status").toValue("COMPLETED"));
    }
}
```
