```java title="Convention-based FromAll attribute"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromAll;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ProductRenamed(String name, int version) {}

@EventType
record ProductPriceChanged(double price, int version) {}

@ReadModel
@FromEvent(eventType = ProductRenamed.class)
@FromEvent(eventType = ProductPriceChanged.class)
record ProductVersionFromAllConvention(
    String name,
    double price,

    @FromAll
    int version
) {}
```
