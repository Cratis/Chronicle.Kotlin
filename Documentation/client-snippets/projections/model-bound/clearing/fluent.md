```kotlin title="Clear at the root, on a child and inside a nested object"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class MbClearingFluentNoted(val note: String)

@EventType
class MbClearingFluentNoteCleared

@EventType
data class MbClearingFluentSummarised(val headline: String, val note: String)

@EventType
class MbClearingFluentSummaryNoteCleared

@EventType
data class MbClearingFluentTaskAdded(val taskId: String, val title: String, val note: String)

@EventType
data class MbClearingFluentTaskNoteCleared(val taskId: String)

data class MbClearingFluentSummary(val headline: String, val note: String?)
data class MbClearingFluentTask(val id: String, val title: String, val note: String?)
data class MbClearingFluentProject(
    val id: String,
    val note: String?,
    val summary: MbClearingFluentSummary?,
    val tasks: List<MbClearingFluentTask>
)

class MbClearingFluentProjectProjection : IProjectionFor<MbClearingFluentProject> {
    override fun define(builder: IProjectionBuilderFor<MbClearingFluentProject>) {
        builder
            .from(MbClearingFluentNoted::class) { it.set(MbClearingFluentProject::note).toProperty("note") }
            .from(MbClearingFluentNoteCleared::class) { it.set(MbClearingFluentProject::note).toValue(null) }
            .nested(MbClearingFluentProject::summary, MbClearingFluentSummary::class) { summary ->
                summary.from(MbClearingFluentSummarised::class) {
                    it.set(MbClearingFluentSummary::headline).toProperty("headline")
                    it.set(MbClearingFluentSummary::note).toProperty("note")
                }.from(MbClearingFluentSummaryNoteCleared::class) {
                    it.set(MbClearingFluentSummary::note).toValue(null)
                }
            }
            .children(MbClearingFluentProject::tasks, MbClearingFluentTask::class) { tasks ->
                tasks.identifiedBy("id")
                    .from(MbClearingFluentTaskAdded::class) {
                        it.usingKey("taskId")
                        it.set(MbClearingFluentTask::title).toProperty("title")
                        it.set(MbClearingFluentTask::note).toProperty("note")
                    }
                    .from(MbClearingFluentTaskNoteCleared::class) {
                        it.usingKey("taskId").set(MbClearingFluentTask::note).toValue(null)
                    }
            }
    }
}
```
