```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.readModels.ReadModel;
import java.util.List;

public class DeclarativeChildRemoval {
    @EventType
    public record GroupCreatedWithRemoval(String name) {}

    @EventType
    public record UserAddedWithRemoval(String userId, String role) {}

    @EventType
    public record UserRemovedWithRemoval(String userId) {}

    public record GroupMemberWithRemoval(String userId, String role) {}

    @ReadModel
    @FromEvent(eventType = GroupCreatedWithRemoval.class)
    public static class GroupWithRemoval {
        public String name = "";

        // Declare the removal on the model-bound collection rather than in the fluent builder.
        @ChildrenFrom(eventType = UserAddedWithRemoval.class, key = "userId", identifiedBy = "userId")
        @RemovedWith(eventType = UserRemovedWithRemoval.class, key = "userId")
        public List<GroupMemberWithRemoval> members = List.of();
    }
}
```
