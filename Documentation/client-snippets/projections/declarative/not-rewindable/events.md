```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class UserActionRecorded(
    val userId: String,
    val actionType: String,
    val details: String
)

@EventType
data class SystemActivityRecorded(
    val componentName: String,
    val eventType: String,
    val data: String
)
```
