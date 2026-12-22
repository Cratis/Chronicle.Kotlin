```kotlin
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType

@EventType
data class UserRegistered(
    @Unique(id = "UniqueEmail") val email: String,
    val displayName: String
)

@EventType
data class UserEmailChanged(@Unique(id = "UniqueEmail") val newEmail: String)
```
