```java title="AutoMap in a nested scope"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandUpdated(String schema) {}

@EventType
record CommandCleared() {}

record SliceForNestedAutoMap(String name, CommandItemForNestedAutoMap command) {}

record CommandItemForNestedAutoMap(String name, String schema) {}

class SliceProjectionForNestedAutoMap implements IProjectionFor<SliceForNestedAutoMap> {
    @Override
    public void define(IProjectionBuilderFor<SliceForNestedAutoMap> builder) {
        builder
            .from(SliceCreated.class)
            .nested("command", CommandItemForNestedAutoMap.class, nested -> {
                nested
                    .from(CommandSet.class)
                    .from(CommandUpdated.class)
                    .clearWith(CommandCleared.class);
            });
    }
}
```
