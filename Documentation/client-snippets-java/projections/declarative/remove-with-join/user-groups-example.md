```java
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.projections.RemovedWithJoin;
import io.cratis.chronicle.readModels.ReadModel;
import java.util.List;

public class GroupMembershipRemoval {
    public record Membership(String groupId, String role) {}

    @ReadModel
    @FromEvent(eventType = UserRegistered.class)
    public static class UserProfile {
        public String username = "";

        // With the events below, put both removal rules on the model-bound collection.
        @ChildrenFrom(eventType = UserJoinedGroup.class, key = "groupId", parentKey = "userId", identifiedBy = "groupId")
        @RemovedWith(eventType = UserLeftGroup.class, key = "groupId", parentKey = "userId")
        @RemovedWithJoin(eventType = GroupDisbanded.class)
        public List<Membership> memberships = List.of();
    }
}
```
