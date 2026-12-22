```kotlin
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType

@EventType
data class ProjectCreated(@Unique val name: String, val description: String)
```
