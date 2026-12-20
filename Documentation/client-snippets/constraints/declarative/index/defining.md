```kotlin
import io.cratis.chronicle.constraints.RemoveConstraint
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType

// Use model-bound annotations to pair a uniqueness rule with its release event.
@EventType
data class ConstraintsDeclarativeIndexProjectCreated(
    @Unique(id = "UniqueProjectName") val name: String
)

@EventType
@RemoveConstraint("UniqueProjectName")
class ConstraintsDeclarativeIndexProjectRemoved
```
