```java title="Clear at the root, on a child and inside a nested object"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.List;

@EventType
record NoteAdded(String note) {}

@EventType
record NoteCleared() {}

@EventType
record SummaryAdded(String headline, String note) {}

@EventType
record SummaryNoteCleared() {}

@EventType
record TaskAdded(String taskId, String title, String note) {}

@EventType
record TaskNoteCleared(String taskId) {}

record MbClearingFluentSummary(String headline, String note) {}

record MbClearingFluentTask(String id, String title, String note) {}

record MbClearingFluentProject(String id, String note, MbClearingFluentSummary summary, List<MbClearingFluentTask> tasks) {}

class MbClearingFluentProjectProjection implements IProjectionFor<MbClearingFluentProject> {
    @Override
    public void define(IProjectionBuilderFor<MbClearingFluentProject> builder) {
        builder
            .from(NoteAdded.class, noted -> noted.set("note").toProperty("note"))
            .from(NoteCleared.class, cleared -> cleared.set("note").toValue(null))
            .nested("summary", MbClearingFluentSummary.class, summary -> {
                summary.from(SummaryAdded.class, summarised -> {
                    summarised.set("headline").toProperty("headline");
                    summarised.set("note").toProperty("note");
                }).from(SummaryNoteCleared.class, cleared -> cleared.set("note").toValue(null));
            })
            .children("tasks", MbClearingFluentTask.class, tasks -> {
                tasks.identifiedBy("id")
                    .from(TaskAdded.class, added -> {
                        added.usingKey("taskId");
                        added.set("title").toProperty("title");
                        added.set("note").toProperty("note");
                    })
                    .from(TaskNoteCleared.class, cleared -> cleared.usingKey("taskId").set("note").toValue(null));
            });
    }
}
```
