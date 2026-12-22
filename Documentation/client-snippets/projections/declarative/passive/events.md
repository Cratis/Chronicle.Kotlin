```kotlin
import io.cratis.chronicle.events.EventType
import java.time.Instant

@EventType
data class UserCreated(val name: String, val email: String)

@EventType
data class UserUpdated(val name: String, val email: String)

@EventType
data class UserLoggedIn(val loginTime: Instant)
```
