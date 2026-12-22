```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWithJoin
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class EmployeeHired(val name: String)

@EventType
data class EmployeeAssignedToProject(val employeeId: String, val projectId: String)

@EventType
data class ProjectCancelled(val projectId: String)

data class DecRemoveWithJoinExplicitEmployeeProject(val projectId: String = "")

@ReadModel
@FromEvent(EmployeeHired::class)
data class DecRemoveWithJoinExplicitEmployee(
    val name: String = "",
    // Configure the matching keys on the model-bound collection rather than in the fluent builder.
    @ChildrenFrom(EmployeeAssignedToProject::class, key = "projectId", parentKey = "employeeId", identifiedBy = "projectId")
    @RemovedWithJoin(ProjectCancelled::class, key = "projectId")
    val projects: List<DecRemoveWithJoinExplicitEmployeeProject> = emptyList()
)
```
