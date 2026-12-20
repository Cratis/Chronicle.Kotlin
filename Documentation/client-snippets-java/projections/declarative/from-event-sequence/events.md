```java
import io.cratis.chronicle.events.EventType;

@EventType
record OrderCreated(
    String orderNumber,
    String customerId,
    double totalAmount) {}

@EventType
record OrderUpdated(
    String orderNumber,
    double newTotalAmount) {}

@EventType
record OrderShipped(
    String orderNumber,
    String shippedAt) {}
```
