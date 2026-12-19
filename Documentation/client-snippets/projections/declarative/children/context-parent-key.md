```kotlin title="Parent key from context"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class GroupCreatedWithContextParentKey(val name: String)

@EventType
data class UserAddedWithContextParentKey(val userId: String, val role: String)

data class GroupMemberWithContextParentKey(val userId: String, val role: String)
data class GroupWithContextParentKey(val name: String, val members: List<GroupMemberWithContextParentKey>)

class GroupWithContextParentKeyProjection : IProjectionFor<GroupWithContextParentKey> {
    override fun define(builder: IProjectionBuilderFor<GroupWithContextParentKey>) {
        builder
            .from(GroupCreatedWithContextParentKey::class)
            .children(GroupWithContextParentKey::members, GroupMemberWithContextParentKey::class) { children ->
                children.identifiedBy("userId")
                    // The parent key defaults to the event source ID from the context.
                    .from(UserAddedWithContextParentKey::class) { it.usingKey("userId") }
            }
    }
}
```
