```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandCleared() {}

record NodDeclarativeSlice(String name, NodDeclarativeCommandItem command) {}

record NodDeclarativeCommandItem(String name, String schema) {}

class NodDeclarativeSliceProjection implements IProjectionFor<NodDeclarativeSlice> {
    @Override
    public void define(IProjectionBuilderFor<NodDeclarativeSlice> builder) {
        builder
            .from(SliceCreated.class)
            .nested("command", NodDeclarativeCommandItem.class, nested -> {
                nested
                    .from(CommandSet.class)
                    .clearWith(CommandCleared.class);
            });
    }
}
```
