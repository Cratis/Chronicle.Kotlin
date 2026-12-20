```java title="Nested object projection"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandCleared() {}

record SliceForNestedBasic(String name, CommandItemForNestedBasic command) {}

record CommandItemForNestedBasic(String name, String schema) {}

class SliceProjectionForNestedBasic implements IProjectionFor<SliceForNestedBasic> {
    @Override
    public void define(IProjectionBuilderFor<SliceForNestedBasic> builder) {
        builder
            .from(SliceCreated.class)
            .nested("command", CommandItemForNestedBasic.class, nested -> {
                nested
                    .from(CommandSet.class)
                    .clearWith(CommandCleared.class);
            });
    }
}
```
