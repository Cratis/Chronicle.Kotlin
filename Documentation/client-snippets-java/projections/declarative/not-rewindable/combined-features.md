```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;
import io.cratis.chronicle.projections.Projection;
import io.cratis.chronicle.readModels.Passive;

import java.time.Instant;

@EventType
record DecNotRewindableOrderReceived(String orderId) {}

@EventType
record DecNotRewindableOrderProcessing(String orderId) {}

@EventType
record DecNotRewindableOrderCompleted(String orderId) {}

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
            .from(DecNotRewindableOrderReceived.class, received -> received.set("status").toValue("RECEIVED"))
            .from(DecNotRewindableOrderProcessing.class, processing -> processing.set("status").toValue("PROCESSING"))
            .from(DecNotRewindableOrderCompleted.class, completed -> completed.set("status").toValue("COMPLETED"));
    }
}
```
