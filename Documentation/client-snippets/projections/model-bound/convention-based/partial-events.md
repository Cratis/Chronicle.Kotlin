```kotlin title="Partial event shapes"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class UserRegistered(
    val email: String
)

@EventType
data class UserCompleted(
    val firstName: String,
    val lastName: String,
    val phone: String
)

@ReadModel
@FromEvent(UserRegistered::class)
@FromEvent(UserCompleted::class)
data class ConventionPartialUser(
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = ""
)
```
