```kotlin
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType

@EventType
data class UcUserRegistered(@Unique(id = "UniqueEmail") val email: String, val displayName: String)
```
