```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

import java.util.Collections;
import java.util.List;

// Events
@EventType
record OrderCreated(String customerName) {}

@EventType
record LineItemAdded(
    String itemId,
    String productName,
    int initialQuantity,
    double unitPrice) {}

@EventType
record QuantityAdjusted(String itemId, int newQuantity) {}

@EventType
record LineItemRemoved(String itemId) {}

// Read Models
@ReadModel
@FromEvent(eventType = OrderCreated.class)
class MbChildrenFullOrder {
    @SetFrom(propertyPath = "customerName", eventType = OrderCreated.class)
    public String customer = "";

    @ChildrenFrom(eventType = LineItemAdded.class, key = "itemId", identifiedBy = "itemId")
    @ChildrenFrom(eventType = QuantityAdjusted.class, key = "itemId", identifiedBy = "itemId")
    @RemovedWith(eventType = LineItemRemoved.class, key = "itemId")
    public List<MbChildrenFullOrderLine> lines = Collections.emptyList();
}

class MbChildrenFullOrderLine {
    public String itemId = "";

    @SetFrom(propertyPath = "productName", eventType = LineItemAdded.class)
    public String product = "";

    @SetFrom(propertyPath = "initialQuantity", eventType = LineItemAdded.class)
    @SetFrom(propertyPath = "newQuantity", eventType = QuantityAdjusted.class)
    public int quantity = 0;

    @SetFrom(propertyPath = "unitPrice", eventType = LineItemAdded.class)
    public double unitPrice = 0.0;
}
```
