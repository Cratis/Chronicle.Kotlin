```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.Passive
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class SnapshotCreated(val data: String)

@Passive
@ReadModel
@FromEvent(SnapshotCreated::class)
data class MbPassiveHistoricalSnapshot(
    @SetFrom("data", SnapshotCreated::class)
    val data: String = ""
)
```
