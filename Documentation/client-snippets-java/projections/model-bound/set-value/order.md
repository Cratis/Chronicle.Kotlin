```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetValue;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record OrderPlaced(String customerName) {}

@EventType
record OrderCanceled() {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
@FromEvent(eventType = OrderCanceled.class)
class MbSetValueOrder {
    @SetFrom(propertyPath = "customerName", eventType = OrderPlaced.class)
    public String customerName = "";

    @SetValue(eventType = OrderPlaced.class, value = "active")
    @SetValue(eventType = OrderCanceled.class, value = "canceled")
    public String status = "";
}
```
