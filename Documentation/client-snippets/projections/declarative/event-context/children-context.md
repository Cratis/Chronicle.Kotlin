```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.time.Instant

@EventType
data class DecEventContextActivityPerformed(val activityId: String, val activityType: String)

data class DecEventContextActivityLogEntry(val activityId: String, val timestamp: Instant, val sequenceNumber: Long)
data class DecEventContextUserWithActivityLog(val activityLog: List<DecEventContextActivityLogEntry>)

class DecEventContextUserActivityLogProjection : IProjectionFor<DecEventContextUserWithActivityLog> {
    override fun define(builder: IProjectionBuilderFor<DecEventContextUserWithActivityLog>) {
        builder.children(DecEventContextUserWithActivityLog::activityLog, DecEventContextActivityLogEntry::class) { log ->
            log.identifiedBy("activityId").from(DecEventContextActivityPerformed::class) { activity ->
                activity.usingKey("activityId")
                activity.set(DecEventContextActivityLogEntry::timestamp).toEventContextProperty("occurred")
                activity.set(DecEventContextActivityLogEntry::sequenceNumber).toEventContextProperty("sequenceNumber")
            }
        }
    }
}
```
