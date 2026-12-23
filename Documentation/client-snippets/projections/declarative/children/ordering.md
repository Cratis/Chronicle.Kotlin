```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class DecOrderingCommentPosted(val commentId: String, val text: String)

@EventType
data class DecOrderingTaskAdded(val taskId: String, val title: String, val priority: Int)

data class DecOrderingComment(val commentId: String = "", val text: String = "")

data class DecOrderingTask(val taskId: String = "", val title: String = "", val priority: Int = 0)

data class DecOrderingBoard(
    val comments: List<DecOrderingComment> = emptyList(),
    val tasks: List<DecOrderingTask> = emptyList()
)

class DecOrderingBoardProjection : IProjectionFor<DecOrderingBoard> {
    override fun define(builder: IProjectionBuilderFor<DecOrderingBoard>) {
        builder
            .children(DecOrderingBoard::comments, DecOrderingComment::class) { children ->
                children
                    .identifiedBy("commentId")
                    .prepend()
                    .from(DecOrderingCommentPosted::class) { it.usingKey("commentId") }
            }
            .children(DecOrderingBoard::tasks, DecOrderingTask::class) { children ->
                children
                    .identifiedBy("taskId")
                    .orderByDescending("priority")
                    .from(DecOrderingTaskAdded::class) { it.usingKey("taskId") }
            }
    }
}
```
