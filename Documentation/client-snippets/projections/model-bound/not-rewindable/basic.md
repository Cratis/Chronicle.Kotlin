```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.NotRewindable
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AuditEntryRecorded(val message: String, val occurredAt: String)

@ReadModel
@FromEvent(AuditEntryRecorded::class)
@NotRewindable
data class MbNotRewindableAuditLog(
    @SetFrom("message", AuditEntryRecorded::class)
    val message: String = "",

    @SetFrom("occurredAt", AuditEntryRecorded::class)
    val timestamp: String = ""
)
```
