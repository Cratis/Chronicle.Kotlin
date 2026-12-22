```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.Decrement;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Increment;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ItemCreated(String name, int initialQuantity) {}

@EventType
class ItemRestocked {}

@EventType
class ItemSold {}

@ReadModel
@FromEvent(eventType = ItemCreated.class)
@FromEvent(eventType = ItemRestocked.class)
@FromEvent(eventType = ItemSold.class)
class MbCountersInventoryItem {
    @SetFrom(propertyPath = "name", eventType = ItemCreated.class)
    public String name = "";

    @SetFrom(propertyPath = "initialQuantity", eventType = ItemCreated.class)
    @Increment(eventType = ItemRestocked.class)
    @Decrement(eventType = ItemSold.class)
    public int quantity = 0;

    @Count(eventType = ItemRestocked.class)
    public int restockCount = 0;

    @Count(eventType = ItemSold.class)
    public int salesCount = 0;
}
```
