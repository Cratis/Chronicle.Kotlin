```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record ScopedAddressOrderPlaced(String customerName) {}

@EventType
record ScopedAddressProductRegistered(String name) {}

class ScopedAddress {
    public String name = "";
}

class ScopedAddressOrder {
    public ScopedAddress billingAddress;
    public ScopedAddress shippingAddress;
}

class ScopedAddressOrderProjection implements IProjectionFor<ScopedAddressOrder> {
    @Override
    public void define(IProjectionBuilderFor<ScopedAddressOrder> builder) {
        builder
            .from(ScopedAddressOrderPlaced.class)
            // The same ScopedAddress type carries a different mapping in each nested scope.
            .nested("billingAddress", ScopedAddress.class, nested ->
                nested.from(ScopedAddressOrderPlaced.class, fb -> fb.<String>set("name").toProperty("customerName")))
            .nested("shippingAddress", ScopedAddress.class, nested ->
                nested.from(ScopedAddressProductRegistered.class, fb -> fb.<String>set("name").toProperty("name")));
    }
}
```
