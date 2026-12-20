```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ItemAdded(String category) {}

@ReadModel
@FromEvent(eventType = ItemAdded.class, key = "category")
class ArchitectureModelBoundSummary {
    @Count(eventType = ItemAdded.class)
    public int count = 0;
}
```
