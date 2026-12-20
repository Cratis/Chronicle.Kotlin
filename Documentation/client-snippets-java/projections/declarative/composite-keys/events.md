```java title="Events used by composite key projections"
import io.cratis.chronicle.events.EventType;

@EventType
record OrderCreated(
    String customerId,
    String orderNumber,
    String customerName,
    String orderDate) {}

@EventType
record OrderShipped(
    String customerId,
    String orderNumber,
    String shippedDate) {}

@EventType
record UserActionRecorded(
    String userId,
    String action,
    String details) {}
```
