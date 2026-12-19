```kotlin
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType

@EventType
@Unique
data class UcUserRegisteredOnce(val email: String, val displayName: String)
```
