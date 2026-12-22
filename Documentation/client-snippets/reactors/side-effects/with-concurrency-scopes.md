```kotlin
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScope
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.EventTypeDescriptor
import io.cratis.chronicle.observation.Reactor

@EventType
data class BookReserved(val isbn: String)

@EventType(id = "ReservationConfirmed")
data class ReservationConfirmed(val isbn: String)

@EventType(id = "ReservationCancelled")
class ReservationCancelled

@Reactor
class ScopedReservationConfirmationReactor(private val eventLog: IEventLog) {
    suspend fun bookReserved(event: BookReserved, context: EventContext) {
        // Each event source represents one reservation.
        val sourceId = context.eventSourceId
        repeat(3) {
            val history = eventLog.getFromSequenceNumber(EventSequenceNumber.first, sourceId)
            val types = history.map { it.context.eventType }
            // A normal return acknowledges an already-applied effect or a cancelled reservation.
            if (EventTypeDescriptor.parse("ReservationConfirmed") in types ||
                EventTypeDescriptor.parse("ReservationCancelled") in types
            ) return
            check(history.any { it.context.sequenceNumber == context.sequenceNumber }) { "Reservation not found" }

            val scope = ConcurrencyScope(
                sequenceNumber = EventSequenceNumber(history.maxOf { it.context.sequenceNumber }),
                eventSourceId = true
            )
            val result = eventLog.appendMany(
                events = listOf(EventForEventSourceId(sourceId, ReservationConfirmed(event.isbn))),
                concurrencyScopes = mapOf(sourceId to scope)
            ).single()
            if (result.isSuccess) return
            check(result.concurrencyViolation != null) { "Reservation confirmation was not appended" }
            // On conflict, start the decision again from the latest history.
        }
        error("Reservation changed during each confirmation attempt")
    }
}
```
