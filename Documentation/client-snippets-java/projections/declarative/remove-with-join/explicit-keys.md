```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWithJoin;
import io.cratis.chronicle.readModels.ReadModel;
import java.util.List;

public class CrossParentProjectRemoval {
    @EventType
    public record EmployeeHired(String name) {}

    @EventType
    public record EmployeeAssignedToProject(String employeeId, String projectId) {}

    @EventType
    public record ProjectCancelled(String projectId) {}

    public record EmployeeProject(String projectId) {}

    @ReadModel
    @FromEvent(eventType = EmployeeHired.class)
    public static class Employee {
        public String name = "";

        // Configure the matching keys on the model-bound collection rather than in the fluent builder.
        @ChildrenFrom(
            eventType = EmployeeAssignedToProject.class,
            key = "projectId",
            parentKey = "employeeId",
            identifiedBy = "projectId")
        @RemovedWithJoin(eventType = ProjectCancelled.class, key = "projectId")
        public List<EmployeeProject> projects = List.of();
    }
}
```
