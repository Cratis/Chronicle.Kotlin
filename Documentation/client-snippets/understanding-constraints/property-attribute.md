```kotlin
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType

@EventType
data class UcUserRegistered(@property:Unique(id = "UniqueEmail") val email: String, val displayName: String)
```
