```java title="Multiple nested events"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandRenamed(String newName) {}

@EventType
record CommandSchemaUpdated(String updatedSchema) {}

@EventType
record CommandCleared() {}

record SliceForNestedUpdates(String name, CommandItemForNestedUpdates command) {}

record CommandItemForNestedUpdates(String name, String schema) {}

class SliceProjectionForNestedUpdates implements IProjectionFor<SliceForNestedUpdates> {
    @Override
    public void define(IProjectionBuilderFor<SliceForNestedUpdates> builder) {
        builder
            .from(SliceCreated.class)
            .nested("command", CommandItemForNestedUpdates.class, nested -> {
                nested
                    .from(CommandSet.class)
                    .from(CommandRenamed.class, fb -> {
                        fb.<String>set("name").toProperty("newName");
                    })
                    .from(CommandSchemaUpdated.class, fb -> {
                        fb.<String>set("schema").toProperty("updatedSchema");
                    })
                    .clearWith(CommandCleared.class);
            });
    }
}
```
