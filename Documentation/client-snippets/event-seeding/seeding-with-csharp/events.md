```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class UserRegistered(val email: String, val displayName: String)

@EventType
data class EmailVerified(val email: String)

@EventType
data class ProfileUpdated(val displayName: String)

@EventType
data class OrderPlaced(val userId: String, val amount: Double)
```
