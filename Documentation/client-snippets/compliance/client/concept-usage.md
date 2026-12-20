```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class EmployeeRegistered(val name: ComplianceClientPersonName, val department: String)

// also encrypted
@EventType
data class EmployeeNameChanged(val newName: ComplianceClientPersonName)
```
