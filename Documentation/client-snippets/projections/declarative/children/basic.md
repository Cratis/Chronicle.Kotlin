```kotlin title="Projection with children"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class GroupCreated(val name: String, val description: String)

@EventType
data class UserAddedToGroup(val userId: String, val role: String)

@EventType
data class UserRoleChanged(val userId: String, val role: String)

data class GroupForChildren(
    val name: String = "",
    val description: String = "",
    val members: List<GroupMemberForChildren> = emptyList()
)

data class GroupMemberForChildren(
    val userId: String = "",
    val role: String = ""
)

class GroupProjectionForChildren : IProjectionFor<GroupForChildren> {
    override fun define(builder: IProjectionBuilderFor<GroupForChildren>) {
        builder
            .from(GroupCreated::class)
            .children(GroupForChildren::members, GroupMemberForChildren::class) { children ->
                children
                    .identifiedBy("userId")
                    .from(UserAddedToGroup::class) { it.usingKey("userId") }
                    .from(UserRoleChanged::class) { it.usingKey("userId") }
            }
    }
}
```
