```java title="Update a nested object from multiple events"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandRenamed(String name) {}

@EventType
record CommandSchemaUpdated(String schema) {}

@EventType
record CommandCleared() {}

@FromEvent(eventType = CommandSet.class)
@FromEvent(eventType = CommandRenamed.class)
@FromEvent(eventType = CommandSchemaUpdated.class)
@ClearWith(eventType = CommandCleared.class)
record CommandItemNestedMultipleFrom(String name, String schema) {}
```
