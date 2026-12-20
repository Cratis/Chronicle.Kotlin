```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Join;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record OrderPlaced(String customerId, double amount) {}

@EventType
record CustomerCreated(String name) {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
class MbJoinsOrderSummary {
    @SetFrom(propertyPath = "amount", eventType = OrderPlaced.class)
    public double amount = 0.0;

    @SetFrom(propertyPath = "customerId", eventType = OrderPlaced.class)
    public String customerId = "";

    @Join(eventType = CustomerCreated.class, on = "customerId", eventPropertyName = "name")
    public String customerName = "";
}
```
