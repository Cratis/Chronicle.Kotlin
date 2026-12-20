```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.Decrement;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Increment;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

import java.util.Collections;
import java.util.List;

@EventType
record ItemAddedToCart(
    String itemId,
    String productName,
    double price,
    int initialQuantity) {}

@EventType
record QuantityIncreased(String itemId) {}

@EventType
record QuantityDecreased(String itemId) {}

@ReadModel
@FromEvent(eventType = ItemAddedToCart.class)
class MbChildrenCountersShoppingCart {
    @ChildrenFrom(eventType = ItemAddedToCart.class, key = "itemId", identifiedBy = "itemId")
    @ChildrenFrom(eventType = QuantityIncreased.class, key = "itemId", identifiedBy = "itemId")
    @ChildrenFrom(eventType = QuantityDecreased.class, key = "itemId", identifiedBy = "itemId")
    public List<MbChildrenCountersCartItem> items = Collections.emptyList();
}

// Child type with its own projection attributes
class MbChildrenCountersCartItem {
    public String itemId = "";

    @SetFrom(propertyPath = "productName", eventType = ItemAddedToCart.class)
    public String productName = "";

    @SetFrom(propertyPath = "price", eventType = ItemAddedToCart.class)
    public double price = 0.0;

    @SetFrom(propertyPath = "initialQuantity", eventType = ItemAddedToCart.class)
    @Increment(eventType = QuantityIncreased.class)
    @Decrement(eventType = QuantityDecreased.class)
    public int quantity = 0;
}
```
