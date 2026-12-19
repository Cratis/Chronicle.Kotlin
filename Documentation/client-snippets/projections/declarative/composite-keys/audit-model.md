```kotlin title="Composite audit key and read model"
import java.time.Instant

data class AuditEntryKey(val userId: String, val timestamp: Instant)

data class AuditEntryWithCompositeKey(val id: AuditEntryKey, val action: String, val details: String)
```
