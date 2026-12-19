```kotlin title="Composite key from event content and context"
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

class AuditEntryProjectionWithCompositeKey : IProjectionFor<AuditEntryWithCompositeKey> {
    override fun define(builder: IProjectionBuilderFor<AuditEntryWithCompositeKey>) {
        builder.from(CompositeUserAction::class) { action ->
            action.usingCompositeKey { key ->
                key.property("userId", "userId")
                    .toEventContextProperty("timestamp", "Occurred")
            }
        }
    }
}
```
