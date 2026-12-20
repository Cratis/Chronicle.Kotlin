```java title="Disable AutoMap on a nested type"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.NoAutoMap;
import io.cratis.chronicle.projections.SetFrom;

@EventType
record CommandSet(String commandName, String schema) {}

@EventType
record CommandCleared() {}

@FromEvent(eventType = CommandSet.class)
@ClearWith(eventType = CommandCleared.class)
@NoAutoMap
record CommandItemNestedNoAutoMap(
    @SetFrom(propertyPath = "commandName", eventType = CommandSet.class)
    String name,

    @SetFrom(propertyPath = "schema", eventType = CommandSet.class)
    String schema
) {}
```
