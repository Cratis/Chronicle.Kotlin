```java title="Explicit mappings on a nested type"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;

@EventType
record CommandSet(String commandName, String jsonSchema) {}

@EventType
record CommandSchemaUpdated(String updatedSchema) {}

@EventType
record CommandCleared() {}

@FromEvent(eventType = CommandSet.class)
@FromEvent(eventType = CommandSchemaUpdated.class)
@ClearWith(eventType = CommandCleared.class)
record CommandItemNestedExplicit(
    @SetFrom(propertyPath = "commandName", eventType = CommandSet.class)
    String name,

    @SetFrom(propertyPath = "jsonSchema", eventType = CommandSet.class)
    @SetFrom(propertyPath = "updatedSchema", eventType = CommandSchemaUpdated.class)
    String schema
) {}
```
