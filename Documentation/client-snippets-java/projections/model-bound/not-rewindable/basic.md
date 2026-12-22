```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.NotRewindable;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AuditEntryRecorded(String message, String occurredAt) {}

@ReadModel
@FromEvent(eventType = AuditEntryRecorded.class)
@NotRewindable
class MbNotRewindableAuditLog {
    @SetFrom(propertyPath = "message", eventType = AuditEntryRecorded.class)
    public String message = "";

    @SetFrom(propertyPath = "occurredAt", eventType = AuditEntryRecorded.class)
    public String timestamp = "";
}
```
