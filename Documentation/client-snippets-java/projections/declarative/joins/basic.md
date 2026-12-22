```java
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

class DecJoinsUserProjection implements IProjectionFor<DecJoinsUser> {
    @Override
    public void define(IProjectionBuilderFor<DecJoinsUser> builder) {
        builder
            .from(UserCreated.class)
            .from(UserAssignedToGroup.class, fb -> {
                fb.usingKey("userId");
                fb.set("groupId").toEventSourceId();
            })
            .join(GroupCreated.class, jb -> {
                jb.on("groupId");
            })
            .join(GroupRenamed.class, jb -> {
                jb.on("groupId");
            });
    }
}
```
