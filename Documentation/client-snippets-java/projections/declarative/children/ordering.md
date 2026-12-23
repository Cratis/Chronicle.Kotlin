```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;
import java.util.ArrayList;
import java.util.List;

@EventType
record DecOrderingCommentPosted(String commentId, String text) {}

@EventType
record DecOrderingTaskAdded(String taskId, String title, int priority) {}

class DecOrderingComment {
    public String commentId = "";
    public String text = "";
}

class DecOrderingTask {
    public String taskId = "";
    public String title = "";
    public int priority = 0;
}

class DecOrderingBoard {
    public List<DecOrderingComment> comments = new ArrayList<>();
    public List<DecOrderingTask> tasks = new ArrayList<>();
}

class DecOrderingBoardProjection implements IProjectionFor<DecOrderingBoard> {
    @Override
    public void define(IProjectionBuilderFor<DecOrderingBoard> builder) {
        builder
            .children("comments", DecOrderingComment.class, children -> children
                .identifiedBy("commentId")
                .prepend()
                .from(DecOrderingCommentPosted.class, fb -> fb.usingKey("commentId")))
            .children("tasks", DecOrderingTask.class, children -> children
                .identifiedBy("taskId")
                .orderByDescending("priority")
                .from(DecOrderingTaskAdded.class, fb -> fb.usingKey("taskId")));
    }
}
```
