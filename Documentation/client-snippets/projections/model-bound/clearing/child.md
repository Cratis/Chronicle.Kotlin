```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetValue
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class TaskListStarted(val name: String)

@EventType
data class TaskAdded(val listId: String, val taskId: String, val title: String, val due: String)

@EventType
data class TaskDeferred(val listId: String, val taskId: String)

data class MbClearingTask(
    val taskId: String = "",

    @SetFrom("title", TaskAdded::class)
    val title: String = "",

    @SetFrom("due", TaskAdded::class)
    @SetValue(TaskDeferred::class, clear = true)
    val due: String? = null
)

@ReadModel
@FromEvent(TaskListStarted::class)
data class MbClearingTaskList(
    @ChildrenFrom(TaskAdded::class, key = "taskId", identifiedBy = "taskId", parentKey = "listId")
    @ChildrenFrom(TaskDeferred::class, key = "taskId", identifiedBy = "taskId", parentKey = "listId")
    val tasks: List<MbClearingTask> = emptyList()
)
```
