```kotlin
import io.cratis.chronicle.IEventStore

class TrialCancellation(private val store: IEventStore) {
    suspend fun cancel(vesselId: String): Boolean {
        val result = store.eventLog.cancelScheduledAppend("trial:$vesselId")

        // Cancelled now or earlier: the event is guaranteed never to be appended by this schedule.
        // Delivered or delivering: it is too late.
        return result.isCancelled
    }
}
```
