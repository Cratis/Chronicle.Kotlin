```java title="Composite audit key and read model"
import java.time.Instant;

record AuditEntryKey(String userId, Instant timestamp) {}

record AuditEntryWithCompositeKey(AuditEntryKey id, String action, String details) {}
```
