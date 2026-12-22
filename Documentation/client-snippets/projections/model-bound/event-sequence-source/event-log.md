```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ValueRecorded(val data: String)

// No @EventSequence needed — an observer with no event sequence specified observes the event log.
@ReadModel
@FromEvent(ValueRecorded::class)
data class MbEventSeqLocalSnapshot(
    @SetFrom("data", ValueRecorded::class)
    val data: String = ""
)
```
