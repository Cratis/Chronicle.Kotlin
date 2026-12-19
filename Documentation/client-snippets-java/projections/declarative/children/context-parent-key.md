```java title="Parent key from context"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.List;

@EventType
record GroupCreatedWithContextParentKey(String name) {}

@EventType
record UserAddedWithContextParentKey(String userId, String role) {}

record GroupMemberWithContextParentKey(String userId, String role) {}

record GroupWithContextParentKey(String name, List<GroupMemberWithContextParentKey> members) {}

class GroupWithContextParentKeyProjection implements IProjectionFor<GroupWithContextParentKey> {
    @Override
    public void define(IProjectionBuilderFor<GroupWithContextParentKey> builder) {
        builder
            .from(GroupCreatedWithContextParentKey.class)
            .children("members", GroupMemberWithContextParentKey.class, children -> {
                children.identifiedBy("userId")
                    // The parent key defaults to the event source ID from the context.
                    .from(UserAddedWithContextParentKey.class, added -> added.usingKey("userId"));
            });
    }
}
```
