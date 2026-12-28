```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;
import java.util.ArrayList;
import java.util.List;

@EventType
record MbOrderingCommentPosted(String commentId, String text) {}

@EventType
record MbOrderingTaskAdded(String taskId, String title, int priority) {}

class MbOrderingComment {
    public String commentId = "";
    public String text = "";
}

class MbOrderingTask {
    public String taskId = "";
    public String title = "";
    public int priority = 0;
}

@ReadModel
@FromEvent(eventType = MbOrderingCommentPosted.class)
class MbOrderingBoard {
    @ChildrenFrom(eventType = MbOrderingCommentPosted.class, key = "commentId", identifiedBy = "commentId", prepend = true)
    public List<MbOrderingComment> comments = new ArrayList<>();

    @ChildrenFrom(eventType = MbOrderingTaskAdded.class, key = "taskId", identifiedBy = "taskId", orderByDescending = "priority")
    public List<MbOrderingTask> tasks = new ArrayList<>();
}
```
