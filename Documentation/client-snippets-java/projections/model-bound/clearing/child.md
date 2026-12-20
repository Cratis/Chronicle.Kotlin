```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ChildrenFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetValue;
import io.cratis.chronicle.readModels.ReadModel;

import java.util.Collections;
import java.util.List;

@EventType
record TaskListStarted(String name) {}

@EventType
record TaskAdded(String listId, String taskId, String title, String due) {}

@EventType
record TaskDeferred(String listId, String taskId) {}

class MbClearingTask {
    public String taskId = "";

    @SetFrom(propertyPath = "title", eventType = TaskAdded.class)
    public String title = "";

    @SetFrom(propertyPath = "due", eventType = TaskAdded.class)
    @SetValue(eventType = TaskDeferred.class, clear = true)
    public String due;
}

@ReadModel
@FromEvent(eventType = TaskListStarted.class)
class MbClearingTaskList {
    @ChildrenFrom(eventType = TaskAdded.class, key = "taskId", identifiedBy = "taskId", parentKey = "listId")
    @ChildrenFrom(eventType = TaskDeferred.class, key = "taskId", identifiedBy = "taskId", parentKey = "listId")
    public List<MbClearingTask> tasks = Collections.emptyList();
}
```
