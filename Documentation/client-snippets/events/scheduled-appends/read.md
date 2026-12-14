```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.ScheduledAppendState

class TrialReport(private val store: IEventStore) {
    suspend fun report(vesselId: String) {
        val one = store.eventLog.getScheduledAppend("trial:$vesselId")
        if (one?.state == ScheduledAppendState.FAILED) {
            println("${one.key} failed after ${one.attempts} attempts: ${one.lastError}")
        }

        val pending = store.eventLog.getScheduledAppends(vesselId, ScheduledAppendState.PENDING)
        for (schedule in pending) {
            println("${schedule.key} is due ${schedule.due}")
        }
    }
}
```
