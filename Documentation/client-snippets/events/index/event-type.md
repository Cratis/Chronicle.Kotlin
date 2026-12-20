```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class EmployeeRegistered(val firstName: String = "", val lastName: String = "")
```
