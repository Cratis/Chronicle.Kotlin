```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class GroupCreatedWithRemoval(val name: String)

@EventType
data class UserAddedWithRemoval(val userId: String, val role: String)

@EventType
data class UserRemovedWithRemoval(val userId: String)

data class GroupMemberWithRemoval(val userId: String = "", val role: String = "")

@ReadModel
@FromEvent(GroupCreatedWithRemoval::class)
data class GroupWithRemoval(
    val name: String = "",
    // Declare the removal on the model-bound collection rather than in the fluent builder.
    @ChildrenFrom(UserAddedWithRemoval::class, key = "userId", identifiedBy = "userId")
    @RemovedWith(UserRemovedWithRemoval::class, key = "userId")
    val members: List<GroupMemberWithRemoval> = emptyList()
)
```
