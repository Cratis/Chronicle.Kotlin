```kotlin title="Combine specific mappings with every-event metadata"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.FromEvery
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class UserRegistered(val name: String, val email: String)

@EventType
data class UserNameChanged(val newName: String)

@EventType
data class UserEmailChanged(val newEmail: String)

@ReadModel
@FromEvent(UserRegistered::class)
@FromEvent(UserNameChanged::class)
@FromEvent(UserEmailChanged::class)
data class UserProfileFromEvery(
    @SetFrom("name", UserRegistered::class)
    @SetFrom("newName", UserNameChanged::class)
    val name: String = "",

    @SetFrom("email", UserRegistered::class)
    @SetFrom("newEmail", UserEmailChanged::class)
    val email: String = "",

    @FromEvery(contextProperty = "occurred")
    val lastUpdated: String = ""
)
```
