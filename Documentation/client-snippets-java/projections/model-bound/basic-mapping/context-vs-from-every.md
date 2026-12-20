```java title="Specific context vs every event"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.FromEvery;
import io.cratis.chronicle.projections.SetFromContext;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record OrderPlaced(String customerName) {}

@EventType
record OrderShipped(String trackingNumber) {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
@FromEvent(eventType = OrderShipped.class)
class OrderLifecycle {
    @SetFromContext(eventType = OrderPlaced.class, contextProperty = "occurred")
    public String placedAt = "";

    @SetFromContext(eventType = OrderShipped.class, contextProperty = "occurred")
    public String shippedAt;

    @FromEvery(contextProperty = "occurred")
    public String lastModified = "";
}
```
