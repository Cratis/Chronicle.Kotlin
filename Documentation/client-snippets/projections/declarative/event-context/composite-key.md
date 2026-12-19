```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.time.Instant

@EventType
data class DecEventContextUserActionForKey(val userId: String, val actionType: String)

data class DecEventContextEventLogKey(val date: Instant, val sequenceNumber: Long)
data class DecEventContextEventLogEntry(val id: DecEventContextEventLogKey, val actionType: String, val userId: String)

class DecEventContextEventLogProjection : IProjectionFor<DecEventContextEventLogEntry> {
    override fun define(builder: IProjectionBuilderFor<DecEventContextEventLogEntry>) {
        builder.from(DecEventContextUserActionForKey::class) { action ->
            action.usingCompositeKey { key ->
                key.toEventContextProperty("date", "Occurred")
                    .toEventContextProperty("sequenceNumber", "SequenceNumber")
            }
        }
    }
}
```
