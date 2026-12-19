```kotlin
import io.cratis.chronicle.events.EventType
import java.time.Instant

@EventType
data class DecPassiveUserCreated(val name: String, val email: String)

@EventType
data class DecPassiveUserUpdated(val name: String, val email: String)

@EventType
data class DecPassiveUserLoggedIn(val loginTime: Instant)
```
