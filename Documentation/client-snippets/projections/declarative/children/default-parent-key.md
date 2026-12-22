```kotlin title="Default parent key"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class GroupCreated(val name: String)

@EventType
data class UserAdded(val userId: String, val role: String)

data class GroupWithDefaultParentKey(
    val name: String = "",
    val members: List<GroupMemberWithDefaultParentKey> = emptyList()
)

data class GroupMemberWithDefaultParentKey(
    val userId: String = "",
    val role: String = ""
)

class GroupWithDefaultParentKeyProjection : IProjectionFor<GroupWithDefaultParentKey> {
    override fun define(builder: IProjectionBuilderFor<GroupWithDefaultParentKey>) {
        builder
            .from(GroupCreated::class)
            .children(GroupWithDefaultParentKey::members, GroupMemberWithDefaultParentKey::class) { children ->
                children
                    .identifiedBy("userId")
                    .from(UserAdded::class) { it.usingKey("userId") }
            }
    }
}
```
