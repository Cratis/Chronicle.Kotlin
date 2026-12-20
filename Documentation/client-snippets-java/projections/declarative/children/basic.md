```java title="Projection with children"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.List;

@EventType
record GroupCreated(String name, String description) {}

@EventType
record UserAddedToGroup(String userId, String role) {}

@EventType
record UserRoleChanged(String userId, String role) {}

record GroupForChildren(String name, String description, List<GroupMemberForChildren> members) {}

record GroupMemberForChildren(String userId, String role) {}

class GroupProjectionForChildren implements IProjectionFor<GroupForChildren> {
    @Override
    public void define(IProjectionBuilderFor<GroupForChildren> builder) {
        builder
            .from(GroupCreated.class)
            .children("members", GroupMemberForChildren.class, children -> {
                children
                    .identifiedBy("userId")
                    .from(UserAddedToGroup.class, fb -> {
                        fb.usingKey("userId");
                    })
                    .from(UserRoleChanged.class, fb -> {
                        fb.usingKey("userId");
                    });
            });
    }
}
```
