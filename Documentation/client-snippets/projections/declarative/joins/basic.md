```kotlin
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

class DecJoinsUserProjection : IProjectionFor<DecJoinsUser> {
    override fun define(builder: IProjectionBuilderFor<DecJoinsUser>) {
        builder
            .from(UserCreated::class)
            .from(UserAssignedToGroup::class) {
                it.usingKey("userId")
                it.set(DecJoinsUser::groupId).toEventSourceId()
            }
            .join(GroupCreated::class) { it.on(DecJoinsUser::groupId) }
            .join(GroupRenamed::class) { it.on(DecJoinsUser::groupId) }
    }
}
```
