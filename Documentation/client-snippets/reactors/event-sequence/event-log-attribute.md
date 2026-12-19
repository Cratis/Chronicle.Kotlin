```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.EventSequence
import io.cratis.chronicle.observation.Reactor
import java.time.Instant
import java.util.UUID

@EventType
data class EventSequenceLogOrderPlaced(val orderId: UUID)

@Reactor
@EventSequence("event-log")
class EventSequenceLocalAuditReactor(private val writeAudit: suspend (UUID, Instant) -> Unit) {
    suspend fun orderPlaced(event: EventSequenceLogOrderPlaced, context: EventContext) =
        writeAudit(event.orderId, context.occurred)
}
```
