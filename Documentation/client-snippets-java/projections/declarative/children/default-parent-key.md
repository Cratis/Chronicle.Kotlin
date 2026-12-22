```java title="Default parent key"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.List;

@EventType
record GroupCreated(String name) {}

record GroupWithDefaultParentKey(String name, List<GroupMemberWithDefaultParentKey> members) {}

record GroupMemberWithDefaultParentKey(String userId, String role) {}

class GroupWithDefaultParentKeyProjection implements IProjectionFor<GroupWithDefaultParentKey> {
    @Override
    public void define(IProjectionBuilderFor<GroupWithDefaultParentKey> builder) {
        builder
            .from(GroupCreated.class)
            .children("members", GroupMemberWithDefaultParentKey.class, children -> {
                children
                    .identifiedBy("userId")
                    .from(UserAdded.class, fb -> {
                        fb.usingKey("userId");
                    });
            });
    }
}
```
