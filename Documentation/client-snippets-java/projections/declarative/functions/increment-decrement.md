```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record ItemAdded(String name) {}

@EventType
record ItemRemoved(String name) {}

class DecFunctionsInventory {
    public int quantity = 0;
}

class DecFunctionsInventoryProjection implements IProjectionFor<DecFunctionsInventory> {
    @Override
    public void define(IProjectionBuilderFor<DecFunctionsInventory> builder) {
        builder
            .autoMap()
            .from(ItemAdded.class, fb -> {
                fb.increment("quantity");
            })
            .from(ItemRemoved.class, fb -> {
                fb.decrement("quantity");
            });
    }
}
```
