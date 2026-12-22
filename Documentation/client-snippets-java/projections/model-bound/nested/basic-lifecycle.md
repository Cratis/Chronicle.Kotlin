```java title="Nested object lifecycle"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Nested;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandCleared() {}

@ReadModel
@FromEvent(eventType = CommandSet.class)
record SliceWithNestedCommandBasic(
    String name,

    @Nested
    CommandItemNestedBasic command
) {}

@FromEvent(eventType = CommandSet.class)
@ClearWith(eventType = CommandCleared.class)
record CommandItemNestedBasic(String name, String schema) {}
```
