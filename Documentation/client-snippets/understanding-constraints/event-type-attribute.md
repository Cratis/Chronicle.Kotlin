```kotlin
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType

@EventType
@Unique
data class UserRegistered(val email: String, val displayName: String)
```
