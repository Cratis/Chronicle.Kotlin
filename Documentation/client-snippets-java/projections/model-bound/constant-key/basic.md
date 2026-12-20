```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

import java.time.Instant;

@ReadModel
@FromEvent(eventType = MbConstantKeyGlobalOrderSummary.OrderPlaced.class, key = "$value(global)")
public record MbConstantKeyGlobalOrderSummary(
        @SetFrom(propertyPath = "customerName", eventType = MbConstantKeyGlobalOrderSummary.OrderPlaced.class)
        String lastCustomer,
        @SetFrom(propertyPath = "placedAt", eventType = MbConstantKeyGlobalOrderSummary.OrderPlaced.class)
        Instant lastOrderDate) {
    @EventType
    public record OrderPlaced(String customerName, Instant placedAt) {}
}
```
