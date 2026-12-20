```kotlin
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScope
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class ScopedSideEffectBookReserved(val isbn: String)

@EventType
data class ScopedSideEffectReservationConfirmed(val isbn: String)

@Reactor
class ScopedReservationConfirmationReactor(private val eventLog: IEventLog) {
    suspend fun bookReserved(event: ScopedSideEffectBookReserved, context: EventContext) {
        val sourceId = context.eventSourceId
        val scope = ConcurrencyScope(
            sequenceNumber = EventSequenceNumber(context.sequenceNumber),
            eventSourceId = true
        )
        // Submit the scoped batch explicitly instead of returning it from the handler.
        val results = eventLog.appendMany(
            events = listOf(EventForEventSourceId(sourceId, ScopedSideEffectReservationConfirmed(event.isbn))),
            concurrencyScopes = mapOf(sourceId to scope)
        )
        check(results.single().isSuccess) { "Reservation confirmation was not appended" }
    }
}
```
