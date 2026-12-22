```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@EventType
record OrderPlaced(String customerId, BigDecimal totalAmount) {}

@EventType
record OrderShipped(OffsetDateTime shippedAt) {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
@FromEvent(eventType = OrderShipped.class)
class FilteringOrderSummary {
    public String customerId = "";
    public BigDecimal totalAmount = BigDecimal.ZERO;
    public OffsetDateTime shippedAt = null;
}
```
