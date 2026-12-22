```java title="Complete nested object projection"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Nested;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(
    String commandId,
    String name,
    String schema,
    String rules,
    String stateSchema
) {}

@EventType
record CommandRenamed(String commandId, String name) {}

@EventType
record CommandDefinitionUpdated(
    String commandId,
    String schema,
    String rules,
    String stateSchema
) {}

@EventType
record CommandCleared() {}

@ReadModel
@FromEvent(eventType = SliceCreated.class)
record SliceNestedComplete(
    String name,

    @Nested
    CommandItemNestedComplete command
) {}

@FromEvent(eventType = CommandSet.class)
@FromEvent(eventType = CommandRenamed.class)
@FromEvent(eventType = CommandDefinitionUpdated.class)
@ClearWith(eventType = CommandCleared.class)
record CommandItemNestedComplete(
    @SetFrom(propertyPath = "commandId", eventType = CommandSet.class)
    String id,

    @SetFrom(propertyPath = "name", eventType = CommandSet.class)
    @SetFrom(propertyPath = "name", eventType = CommandRenamed.class)
    String name,

    @SetFrom(propertyPath = "schema", eventType = CommandSet.class)
    @SetFrom(propertyPath = "schema", eventType = CommandDefinitionUpdated.class)
    String schema,

    @SetFrom(propertyPath = "rules", eventType = CommandSet.class)
    @SetFrom(propertyPath = "rules", eventType = CommandDefinitionUpdated.class)
    String rules,

    @SetFrom(propertyPath = "stateSchema", eventType = CommandSet.class)
    @SetFrom(propertyPath = "stateSchema", eventType = CommandDefinitionUpdated.class)
    String stateSchema
) {}
```
