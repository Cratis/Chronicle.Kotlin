```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class MetricRecorded(val value: Double)

@EventType
data class ReadingRecorded(val value: Double)

@ReadModel
data class EventProcessingAsyncStats(val total: Double = 0.0)

@Reducer
class EventProcessingAsyncStatsReducer {
    // Async without context
    suspend fun recorded(event: MetricRecorded, current: EventProcessingAsyncStats?): EventProcessingAsyncStats =
        EventProcessingAsyncStats((current?.total ?: 0.0) + event.value)

    // Async with context
    suspend fun recordedWithContext(
        event: ReadingRecorded,
        current: EventProcessingAsyncStats?,
        context: EventContext
    ): EventProcessingAsyncStats =
        EventProcessingAsyncStats((current?.total ?: 0.0) + event.value)
}
```
