```java
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.projections.RemovedWithJoin;
import io.cratis.chronicle.readModels.ReadModel;
import java.util.List;

public class ProjectAssignmentRemoval {
    public record Assignment(String projectId, String role, int allocation) {}

    @ReadModel
    @FromEvent(eventType = DeveloperOnboarded.class)
    public static class DeveloperProfile {
        public String name = "";

        // With the events below, put the removal rules on the model-bound collection.
        @ChildrenFrom(
            eventType = DeveloperAssignedToProject.class,
            key = "projectId",
            parentKey = "developerId",
            identifiedBy = "projectId")
        @RemovedWith(eventType = DeveloperUnassignedFromProject.class, key = "projectId", parentKey = "developerId")
        @RemovedWithJoin(eventType = ProjectCancelled.class)
        @RemovedWithJoin(eventType = ProjectCompleted.class)
        public List<Assignment> currentProjects = List.of();
    }
}
```
