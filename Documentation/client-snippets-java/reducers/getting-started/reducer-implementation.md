```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reducer;
import java.time.Instant;

@EventType
record OrderCreated(String orderId) {}

@EventType
record ItemAddedToOrder(double price, int quantity) {}

@EventType
record ItemRemovedFromOrder(double price, int quantity) {}

@Reducer
class ReducersGettingStartedOrderSummaryReducer {
    ReducersGettingStartedOrderSummary created(OrderCreated event) {
        return new ReducersGettingStartedOrderSummary(event.orderId(), 0.0, 0, Instant.now());
    }

    ReducersGettingStartedOrderSummary itemAdded(
        ItemAddedToOrder event,
        ReducersGettingStartedOrderSummary current) {
        if (current == null) return null; // Skip if order not created yet

        return new ReducersGettingStartedOrderSummary(
            current.orderId(),
            current.totalAmount() + (event.price() * event.quantity()),
            current.itemCount() + event.quantity(),
            Instant.now());
    }

    ReducersGettingStartedOrderSummary itemRemoved(
        ItemRemovedFromOrder event,
        ReducersGettingStartedOrderSummary current) {
        if (current == null) return null; // Skip if order not created yet

        return new ReducersGettingStartedOrderSummary(
            current.orderId(),
            current.totalAmount() - (event.price() * event.quantity()),
            current.itemCount() - event.quantity(),
            Instant.now());
    }
}
```
