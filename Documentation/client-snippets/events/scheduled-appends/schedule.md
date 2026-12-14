```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.ScheduleAppendStatus
import io.cratis.chronicle.eventSequences.ScheduledAppendsNotSupported
import io.cratis.chronicle.events.EventType
import java.time.Duration
import java.time.Instant

@EventType
data class TrialEnded(val endsAt: String)

class TrialService(private val store: IEventStore) {
    suspend fun grantTrial(vesselId: String, days: Long) {
        val endsAt = Instant.now().plus(Duration.ofDays(days))

        try {
            // The key comes from the business meaning. Granting again replaces the pending schedule.
            val result = store.eventLog.scheduleAppend("trial:$vesselId", endsAt, vesselId, TrialEnded(endsAt.toString()))

            if (result.status == ScheduleAppendStatus.REJECTED) {
                println(result.errors.joinToString())
            }
        } catch (e: ScheduledAppendsNotSupported) {
            // The connected kernel is too old; nothing was sent.
        }
    }
}
```
