```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class UserLoggedIn(val username: String)

@EventType
data class UserPerformedAction(val userId: String, val actionType: String)
```
