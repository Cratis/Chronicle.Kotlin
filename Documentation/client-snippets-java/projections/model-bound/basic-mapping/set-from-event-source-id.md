```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.FromEventSourceId;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record MbSourceOrderPlaced(String customerName) {}

@ReadModel
@FromEvent(eventType = MbSourceOrderPlaced.class)
class MbSourceOrderReference {
    @FromEventSourceId
    public String source = "";
}
```
