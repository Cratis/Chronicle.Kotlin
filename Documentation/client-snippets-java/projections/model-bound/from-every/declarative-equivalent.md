```java title="Declarative projection with every-event metadata"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record InventoryRegistered(String productName) {
}

@EventType
record InventoryAdjusted(int quantity) {
}

class InventoryStatusDeclarativeFromEvery {
    public String productName = "";
    public String lastUpdated = "";
}

class InventoryStatusDeclarativeProjection implements IProjectionFor<InventoryStatusDeclarativeFromEvery> {
    @Override
    public void define(IProjectionBuilderFor<InventoryStatusDeclarativeFromEvery> builder) {
        builder
            .from(InventoryRegistered.class)
            .from(InventoryAdjusted.class)
            .fromEvery(every -> {
                every.set("lastUpdated").toEventContextProperty("occurred");
            });
    }
}
```
