```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.Passive;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record SnapshotCreated(String data) {}

@Passive
@ReadModel
@FromEvent(eventType = SnapshotCreated.class)
class MbPassiveHistoricalSnapshot {
    @SetFrom(propertyPath = "data", eventType = SnapshotCreated.class)
    public String data = "";
}
```
