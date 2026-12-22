```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Nested;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(String name, String schema) {}

@EventType
class CommandCleared {}

@ReadModel
@FromEvent(eventType = SliceCreated.class)
class NodSlice {
    public String name = "";

    @Nested
    public NodCommandItem command = null;
}

@FromEvent(eventType = CommandSet.class)
@ClearWith(eventType = CommandCleared.class)
class NodCommandItem {
    public String name = "";
    public String schema = "";
}
```
