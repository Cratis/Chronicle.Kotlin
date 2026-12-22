```java
import io.cratis.chronicle.eventSequences.EventForEventSourceId;
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScopeBuilder;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.EventTypeDescriptor;
import io.cratis.chronicle.java.ConcurrencyScopeBuilderJavaBridge;
import io.cratis.chronicle.java.EventLogJavaBridge;
import io.cratis.chronicle.java.EventSequenceJavaBridge;
import io.cratis.chronicle.observation.Reactor;
import java.util.List;
import java.util.Map;

public class ReactorScopedSideEffects {
    @EventType
    public record BookReserved(String isbn) {}

    @EventType(id = "ReservationConfirmed")
    public record ReservationConfirmed(String isbn) {}

    @EventType(id = "ReservationCancelled")
    public record ReservationCancelled() {}

    @Reactor
    public static class ReservationConfirmationReactor {
        private final IEventLog eventLog;

        public ReservationConfirmationReactor(IEventLog eventLog) {
            this.eventLog = eventLog;
        }

        public void bookReserved(BookReserved event, EventContext context) {
            // Each event source represents one reservation.
            var sourceId = context.getEventSourceId();
            var confirmed = EventTypeDescriptor.parse("ReservationConfirmed");
            var cancelled = EventTypeDescriptor.parse("ReservationCancelled");
            for (int attempt = 0; attempt < 3; attempt++) {
                var history = EventLogJavaBridge.getFromSequenceNumber(eventLog, 0L, sourceId, null);
                var types = history.stream().map(entry -> entry.getContext().getEventType()).toList();
                // A normal return acknowledges an already-applied effect or a cancelled reservation.
                if (types.contains(confirmed) || types.contains(cancelled)) {
                    return;
                }
                if (history.stream().noneMatch(entry -> entry.getContext().getSequenceNumber() == context.getSequenceNumber())) {
                    throw new IllegalStateException("Reservation not found");
                }

                long revision = history.stream().mapToLong(entry -> entry.getContext().getSequenceNumber())
                    .max().orElseThrow();
                var scope = ConcurrencyScopeBuilderJavaBridge.withSequenceNumber(
                    new ConcurrencyScopeBuilder().withEventSourceId(), revision).build();
                var result = EventSequenceJavaBridge.appendMany(
                    eventLog, List.of(new EventForEventSourceId(sourceId, new ReservationConfirmed(event.isbn()))),
                    Map.of(sourceId, scope)).get(0);
                if (result.isSuccess()) {
                    return;
                }
                if (result.getConcurrencyViolation() == null) {
                    throw new IllegalStateException("Reservation confirmation was not appended");
                }
                // On conflict, start the decision again from the latest history.
            }
            throw new IllegalStateException("Reservation changed during each confirmation attempt");
        }
    }
}
```
