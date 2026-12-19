```java title="Composite key from event content and context"
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

class AuditEntryProjectionWithCompositeKey implements IProjectionFor<AuditEntryWithCompositeKey> {
    @Override
    public void define(IProjectionBuilderFor<AuditEntryWithCompositeKey> builder) {
        builder.from(CompositeUserAction.class, action -> {
            action.usingCompositeKey(key -> {
                key.property("userId", "userId").toEventContextProperty("timestamp", "Occurred");
            });
        });
    }
}
```
