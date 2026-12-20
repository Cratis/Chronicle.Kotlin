```java title="Multiple nested objects on one parent"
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
record CommandCleared() {}

@EventType
record ValidationConfigured(String rules, boolean isStrict) {}

@EventType
record ValidationRemoved() {}

@ReadModel
@FromEvent(eventType = SliceCreated.class)
record SliceWithMultipleNestedObjects(
    String name,

    @Nested
    CommandItemNestedMultiple command,

    @Nested
    ValidationConfigNestedMultiple validation
) {}

@FromEvent(eventType = CommandSet.class)
@ClearWith(eventType = CommandCleared.class)
record CommandItemNestedMultiple(String name, String schema) {}

@FromEvent(eventType = ValidationConfigured.class)
@ClearWith(eventType = ValidationRemoved.class)
record ValidationConfigNestedMultiple(String rules, boolean isStrict) {}
```
