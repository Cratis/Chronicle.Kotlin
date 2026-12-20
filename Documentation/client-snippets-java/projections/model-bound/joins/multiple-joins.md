```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Join;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record OrderPlaced(String customerId) {}

@EventType
record CustomerCreated(String name) {}

@EventType
record CustomerUpdated(String email) {}

@EventType
record ShippingAddressSet(String address) {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
class MbJoinsEnrichedOrder {
    @SetFrom(propertyPath = "customerId", eventType = OrderPlaced.class)
    public String customerId = "";

    @Join(eventType = CustomerCreated.class, on = "customerId")
    public String customerName = "";

    @Join(eventType = CustomerUpdated.class, on = "customerId")
    public String customerEmail = "";

    // ShippingAddressSet is raised on the order's own event source, so it joins on the
    // read model's own event source id rather than a separate correlating property.
    @Join(eventType = ShippingAddressSet.class)
    public String shippingAddress = "";
}
```
