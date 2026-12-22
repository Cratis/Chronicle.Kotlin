```kotlin
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.RemovedWithJoin
import io.cratis.chronicle.readModels.ReadModel

data class DecRemoveWithJoinProjectedMembership(val groupId: String = "", val role: String = "")

@ReadModel
@FromEvent(UserRegistered::class)
data class DecRemoveWithJoinProjectedUserProfile(
    val username: String = "",
    // With the events below, put both removal rules on the model-bound collection.
    @ChildrenFrom(UserJoinedGroup::class, key = "groupId", parentKey = "userId", identifiedBy = "groupId")
    @RemovedWith(UserLeftGroup::class, key = "groupId", parentKey = "userId")
    @RemovedWithJoin(GroupDisbanded::class)
    val memberships: List<DecRemoveWithJoinProjectedMembership> = emptyList()
)
```
