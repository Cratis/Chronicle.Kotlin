```java title="Clear a nested object from multiple events"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandCleared() {}

@EventType
record SliceArchived() {}

@FromEvent(eventType = CommandSet.class)
@ClearWith(eventType = CommandCleared.class)
@ClearWith(eventType = SliceArchived.class)
record CommandItemNestedMultipleClear(String name, String schema) {}
```
