```java title="Use the read model property name by convention"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.FromEvery;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ProductRenamed(String name, int version) {}

@EventType
record ProductPriceChanged(double price, int version) {}

@ReadModel
@FromEvent(eventType = ProductRenamed.class)
@FromEvent(eventType = ProductPriceChanged.class)
class ProductVersionFromEveryConvention {
    public String name = "";
    public double price = 0.0;

    @FromEvery
    public int version = 0;
}
```
