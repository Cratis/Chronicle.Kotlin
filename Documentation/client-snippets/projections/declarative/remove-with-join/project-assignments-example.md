```kotlin
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.RemovedWithJoin
import io.cratis.chronicle.readModels.ReadModel

data class DecRemoveWithJoinProjectedAssignment(val projectId: String = "", val role: String = "", val allocation: Int = 0)

@ReadModel
@FromEvent(DeveloperOnboarded::class)
data class DecRemoveWithJoinProjectedDeveloperProfile(
    val name: String = "",
    // With the events below, put the removal rules on the model-bound collection.
    @ChildrenFrom(
        DeveloperAssignedToProject::class,
        key = "projectId",
        parentKey = "developerId",
        identifiedBy = "projectId"
    )
    @RemovedWith(DeveloperUnassignedFromProject::class, key = "projectId", parentKey = "developerId")
    @RemovedWithJoin(ProjectCancelled::class)
    @RemovedWithJoin(ProjectCompleted::class)
    val currentProjects: List<DecRemoveWithJoinProjectedAssignment> = emptyList()
)
```
