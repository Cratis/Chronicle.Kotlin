```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetFromContext;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record OrderPlaced(String customerName) {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
class AuditedOrder {
    @SetFrom(propertyPath = "customerName", eventType = OrderPlaced.class)
    public String customerName = "";

    @SetFromContext(eventType = OrderPlaced.class, contextProperty = "occurred")
    public String orderedAt = "";
}
```
