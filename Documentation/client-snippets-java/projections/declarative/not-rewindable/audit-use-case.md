```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record UserLoginAttemptRecorded(String userId, boolean succeeded) {}

@EventType
record PermissionChanged(String userId, String permission) {}

class DecNotRewindableSecurityAuditEntry {
    public String auditedAt = "";
    public long sequenceNumber = 0;
}

class DecNotRewindableSecurityAuditProjection implements IProjectionFor<DecNotRewindableSecurityAuditEntry> {
    @Override
    public void define(IProjectionBuilderFor<DecNotRewindableSecurityAuditEntry> builder) {
        builder
            .notRewindable()
            .fromEvery(feb -> {
                feb.set("auditedAt").toEventContextProperty("occurred");
                feb.set("sequenceNumber").toEventContextProperty("sequenceNumber");
            })
            .from(UserLoginAttemptRecorded.class)
            .from(PermissionChanged.class);
    }
}
```
