```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.NoAutoMap;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

import java.util.List;

@EventType
record OrderPlaced(String orderId) {}

@EventType
record LineItemAdded(
    String itemId,
    String productName,
    int quantity,
    double price
) {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
record MbChildrenNoAutoMapOrder(
    @ChildrenFrom(eventType = LineItemAdded.class, key = "itemId")
    List<MbChildrenNoAutoMapLineItem> items
) {}

// Now you must use @SetFrom for each property
@NoAutoMap
record MbChildrenNoAutoMapLineItem(
    @SetFrom(propertyPath = "productName", eventType = LineItemAdded.class)
    String productName,

    @SetFrom(propertyPath = "quantity", eventType = LineItemAdded.class)
    int quantity,

    @SetFrom(propertyPath = "price", eventType = LineItemAdded.class)
    double price
) {}
```
