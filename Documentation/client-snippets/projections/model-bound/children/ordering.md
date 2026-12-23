```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class MbOrderingCommentPosted(val commentId: String, val text: String)

@EventType
data class MbOrderingTaskAdded(val taskId: String, val title: String, val priority: Int)

data class MbOrderingComment(val commentId: String = "", val text: String = "")

data class MbOrderingTask(val taskId: String = "", val title: String = "", val priority: Int = 0)

@ReadModel
@FromEvent(MbOrderingCommentPosted::class)
data class MbOrderingBoard(
    @ChildrenFrom(MbOrderingCommentPosted::class, key = "commentId", identifiedBy = "commentId", prepend = true)
    val comments: List<MbOrderingComment> = emptyList(),
    @ChildrenFrom(MbOrderingTaskAdded::class, key = "taskId", identifiedBy = "taskId", orderByDescending = "priority")
    val tasks: List<MbOrderingTask> = emptyList()
)
```
