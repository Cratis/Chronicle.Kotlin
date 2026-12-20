```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWithJoin
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class DecRemoveWithJoinBasicUserCreated(val name: String)

@EventType
data class DecRemoveWithJoinBasicUserAddedToGroup(val userId: String, val groupName: String)

@EventType
class DecRemoveWithJoinBasicGroupDeleted

data class DecRemoveWithJoinBasicUserGroup(val groupId: String = "", val groupName: String = "")

@ReadModel
@FromEvent(DecRemoveWithJoinBasicUserCreated::class)
data class DecRemoveWithJoinBasicUser(
    val name: String = "",
    // Configure cross-parent removal on the collection; both membership and deletion use the group's event source ID.
    @ChildrenFrom(DecRemoveWithJoinBasicUserAddedToGroup::class, parentKey = "userId", identifiedBy = "groupId")
    @RemovedWithJoin(DecRemoveWithJoinBasicGroupDeleted::class)
    val groups: List<DecRemoveWithJoinBasicUserGroup> = emptyList()
)
```
