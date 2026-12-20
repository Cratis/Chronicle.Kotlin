```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class MetricRecorded(val value: Double)

@ReadModel
data class EventProcessingBasicSyncStats(val total: Double = 0.0)

@Reducer
class EventProcessingBasicSyncStatsReducer {
    // Process event and return new state
    fun recorded(event: MetricRecorded, current: EventProcessingBasicSyncStats?): EventProcessingBasicSyncStats =
        EventProcessingBasicSyncStats((current?.total ?: 0.0) + event.value)
}
```
