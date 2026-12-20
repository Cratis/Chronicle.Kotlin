```kotlin title="Multiple convention events"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class UserProfileCreated(
    val name: String,
    val email: String
)

@EventType
data class UserProfileUpdated(
    val name: String,
    val email: String,
    val phone: String
)

@ReadModel
@FromEvent(UserProfileCreated::class)
@FromEvent(UserProfileUpdated::class)
data class ConventionUserProfile(
    val name: String = "",
    val email: String = "",
    val phone: String = ""
)
```
