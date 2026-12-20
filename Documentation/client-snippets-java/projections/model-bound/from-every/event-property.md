```java title="Read a shared event property from every event"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.FromEvery;
import io.cratis.chronicle.readModels.ReadModel;

enum OrderStateFromEvery {
    New,
    Confirmed,
    Shipped
}

@EventType
record OrderConfirmed(OrderStateFromEvery status) {}

@EventType
record OrderShipped(OrderStateFromEvery status) {}

@ReadModel
@FromEvent(eventType = OrderConfirmed.class)
@FromEvent(eventType = OrderShipped.class)
class OrderStatusFromEvery {
    @FromEvery(property = "status")
    public OrderStateFromEvery currentStatus = OrderStateFromEvery.New;
}
```
