```kotlin title="Model-bound set mapping"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class UserRegistered(
    val name: String,
    val email: String
)

@ReadModel
@FromEvent(UserRegistered::class)
data class UserContact(
    @SetFrom("email", UserRegistered::class)
    val email: String = "",

    @SetFrom("name", UserRegistered::class)
    val name: String = ""
)
```
