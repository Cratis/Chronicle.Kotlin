```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class GroupCreated(val name: String)

@EventType
data class UserAdded(val userId: String, val role: String)

@EventType
data class UserRemoved(val userId: String)

data class GroupMemberWithRemoval(val userId: String = "", val role: String = "")

@ReadModel
@FromEvent(GroupCreated::class)
data class GroupWithRemoval(
    val name: String = "",
    // Declare the removal on the model-bound collection rather than in the fluent builder.
    @ChildrenFrom(UserAdded::class, key = "userId", identifiedBy = "userId")
    @RemovedWith(UserRemoved::class, key = "userId")
    val members: List<GroupMemberWithRemoval> = emptyList()
)
```
