```kotlin
import io.cratis.chronicle.compliance.Pii
import io.cratis.chronicle.events.EventType

@EventType
data class EmployeeRegistered(
    @Pii val firstName: String,
    @Pii val lastName: String,
    val department: String
)
```
