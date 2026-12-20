```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWithJoin;
import io.cratis.chronicle.readModels.ReadModel;
import java.util.List;

public class CrossParentGroupRemoval {
    @EventType
    public record UserCreated(String name) {}

    @EventType
    public record UserAddedToGroup(String userId, String groupName) {}

    @EventType
    public record GroupDeleted() {}

    public record UserGroup(String groupId, String groupName) {}

    @ReadModel
    @FromEvent(eventType = UserCreated.class)
    public static class User {
        public String name = "";

        // Configure cross-parent removal on the collection; both membership and deletion use the group's event source ID.
        @ChildrenFrom(eventType = UserAddedToGroup.class, parentKey = "userId", identifiedBy = "groupId")
        @RemovedWithJoin(eventType = GroupDeleted.class)
        public List<UserGroup> groups = List.of();
    }
}
```
