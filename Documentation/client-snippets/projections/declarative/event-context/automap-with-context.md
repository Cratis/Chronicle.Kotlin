```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class UserActionRecorded(val userId: String, val actionType: String)

class DecEventContextAuditTrailProjection : IProjectionFor<DecEventContextAuditEntry> {
    override fun define(builder: IProjectionBuilderFor<DecEventContextAuditEntry>) {
        builder
            .autoMap()
            .from(UserActionRecorded::class) {
                it.set(DecEventContextAuditEntry::eventId).toEventContextProperty("sequenceNumber")
                it.set(DecEventContextAuditEntry::occurredAt).toEventContextProperty("occurred")
                it.set(DecEventContextAuditEntry::correlationId).toEventContextProperty("correlationId")
            }
    }
}
```
