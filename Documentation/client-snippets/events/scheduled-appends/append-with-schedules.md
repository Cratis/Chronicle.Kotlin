```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.eventSequences.ScheduledAppendsNotSupported
import io.cratis.chronicle.eventSequences.ScheduledEvent
import io.cratis.chronicle.events.EventType
import java.time.Duration
import java.time.Instant

@EventType
data class TrialGrantedWithEnd(val days: Long)

@EventType
data class TrialExpiredWithEnd(val endsAt: String)

class TrialGrantService(private val store: IEventStore) {
    suspend fun grantTrialWithEnd(vesselId: String, days: Long): Boolean {
        val endsAt = Instant.now().plus(Duration.ofDays(days))

        return try {
            // Both are committed together: nothing is appended or scheduled unless this succeeds.
            val result = store.eventLog.appendManyWithSchedules(
                listOf(EventForEventSourceId(vesselId, TrialGrantedWithEnd(days))),
                // The key comes from the business meaning. Granting again replaces the pending end.
                listOf(ScheduledEvent("trial:$vesselId", endsAt, EventForEventSourceId(vesselId, TrialExpiredWithEnd(endsAt.toString()))))
            )
            result.isSuccess
        } catch (e: ScheduledAppendsNotSupported) {
            // The connected kernel is too old; nothing was sent.
            false
        }
    }
}
```
