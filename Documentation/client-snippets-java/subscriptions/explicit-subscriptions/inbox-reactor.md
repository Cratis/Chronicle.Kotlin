```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;

@EventType
record OrderPlaced(String orderId, double amount) {}

@Reactor
class SubscriptionsExplicitIncomingOrdersReactor {
    void orderPlaced(OrderPlaced event, EventContext context) {
        handleIncomingOrder(event.orderId(), event.amount());
    }

    private void handleIncomingOrder(String id, double amount) {}
}
```
