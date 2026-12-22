```java title="Multiple nested objects"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandCleared() {}

@EventType
record ValidationConfigured(String ruleName) {}

@EventType
record ValidationRemoved() {}

record SliceWithMultipleNested(
    String name,
    CommandItemWithMultipleNested command,
    ValidationConfigWithMultipleNested validation) {}

record CommandItemWithMultipleNested(String name, String schema) {}

record ValidationConfigWithMultipleNested(String ruleName) {}

class SliceProjectionWithMultipleNested implements IProjectionFor<SliceWithMultipleNested> {
    @Override
    public void define(IProjectionBuilderFor<SliceWithMultipleNested> builder) {
        builder
            .from(SliceCreated.class)
            .nested("command", CommandItemWithMultipleNested.class, nested -> {
                nested
                    .from(CommandSet.class)
                    .clearWith(CommandCleared.class);
            })
            .nested("validation", ValidationConfigWithMultipleNested.class, nested -> {
                nested
                    .from(ValidationConfigured.class)
                    .clearWith(ValidationRemoved.class);
            });
    }
}
```
