```java title="Clear at the root, on a child and inside a nested object"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.List;

@EventType
record MbClearingFluentNoted(String note) {}

@EventType
record MbClearingFluentNoteCleared() {}

@EventType
record MbClearingFluentSummarised(String headline, String note) {}

@EventType
record MbClearingFluentSummaryNoteCleared() {}

@EventType
record MbClearingFluentTaskAdded(String taskId, String title, String note) {}

@EventType
record MbClearingFluentTaskNoteCleared(String taskId) {}

record MbClearingFluentSummary(String headline, String note) {}

record MbClearingFluentTask(String id, String title, String note) {}

record MbClearingFluentProject(String id, String note, MbClearingFluentSummary summary, List<MbClearingFluentTask> tasks) {}

class MbClearingFluentProjectProjection implements IProjectionFor<MbClearingFluentProject> {
    @Override
    public void define(IProjectionBuilderFor<MbClearingFluentProject> builder) {
        builder
            .from(MbClearingFluentNoted.class, noted -> noted.set("note").toProperty("note"))
            .from(MbClearingFluentNoteCleared.class, cleared -> cleared.set("note").toValue(null))
            .nested("summary", MbClearingFluentSummary.class, summary -> {
                summary.from(MbClearingFluentSummarised.class, summarised -> {
                    summarised.set("headline").toProperty("headline");
                    summarised.set("note").toProperty("note");
                }).from(MbClearingFluentSummaryNoteCleared.class, cleared -> cleared.set("note").toValue(null));
            })
            .children("tasks", MbClearingFluentTask.class, tasks -> {
                tasks.identifiedBy("id")
                    .from(MbClearingFluentTaskAdded.class, added -> {
                        added.usingKey("taskId");
                        added.set("title").toProperty("title");
                        added.set("note").toProperty("note");
                    })
                    .from(MbClearingFluentTaskNoteCleared.class, cleared -> cleared.usingKey("taskId").set("note").toValue(null));
            });
    }
}
```
