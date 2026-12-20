```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reducer;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record OrderOpened(String orderId) {}

@EventType
record ItemAdded(double amount) {}

@EventType
record OrderClosed(String reason) {}

@ReadModel
record ReducersSignaturesOrder(String orderId, double total, String closedAt) {
    ReducersSignaturesOrder() {
        this("", 0.0, "");
    }
}

@Reducer
class ReducersSignaturesOrderReducer {
    // (event) - the state so far is not needed
    ReducersSignaturesOrder opened(OrderOpened event) {
        return new ReducersSignaturesOrder(event.orderId(), 0.0, "");
    }

    // (event, current) - current is null until the first event for an event source
    ReducersSignaturesOrder itemAdded(ItemAdded event, ReducersSignaturesOrder current) {
        if (current == null) return null;
        return new ReducersSignaturesOrder(
            current.orderId(),
            current.total() + event.amount(),
            current.closedAt());
    }

    // (event, current, context) - context carries the event's metadata
    ReducersSignaturesOrder closed(
            OrderClosed event,
            ReducersSignaturesOrder current,
            EventContext context) {
        if (current == null) return null;
        return new ReducersSignaturesOrder(
            current.orderId(),
            current.total(),
            context.getOccurred().toString());
    }
}
```
