```java title="Clear a nested object"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandCleared() {}

@FromEvent(eventType = CommandSet.class)
@ClearWith(eventType = CommandCleared.class)
record CommandItemNestedClear(String name, String schema) {}
```
