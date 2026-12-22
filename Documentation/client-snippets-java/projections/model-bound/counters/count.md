```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
class OrderPlaced {}

@EventType
class OrderCancelled {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
@FromEvent(eventType = OrderCancelled.class)
class MbCountersEventMetrics {
    @Count(eventType = OrderPlaced.class)
    public int totalOrders = 0;

    @Count(eventType = OrderCancelled.class)
    public int cancelledOrders = 0;
}
```
