```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

import java.time.Instant;

@ReadModel
@FromEvent(eventType = MbConstantKeyGlobalOrderSummary.MbConstantKeyOrderPlaced.class, key = "$value(global)")
public record MbConstantKeyGlobalOrderSummary(
        @SetFrom(propertyPath = "customerName", eventType = MbConstantKeyGlobalOrderSummary.MbConstantKeyOrderPlaced.class)
        String lastCustomer,
        @SetFrom(propertyPath = "placedAt", eventType = MbConstantKeyGlobalOrderSummary.MbConstantKeyOrderPlaced.class)
        Instant lastOrderDate) {
    @EventType
    public record MbConstantKeyOrderPlaced(String customerName, Instant placedAt) {}
}
```
