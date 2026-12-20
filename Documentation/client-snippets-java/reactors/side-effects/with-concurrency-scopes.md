```java
import io.cratis.chronicle.eventSequences.EventForEventSourceId;
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScopeBuilder;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.ConcurrencyScopeBuilderJavaBridge;
import io.cratis.chronicle.java.EventSequenceJavaBridge;
import io.cratis.chronicle.observation.Reactor;
import java.util.List;
import java.util.Map;

public class ReactorScopedSideEffects {
    @EventType
    public record BookReserved(String isbn) {}

    @EventType
    public record ReservationConfirmed(String isbn) {}

    @Reactor
    public static class ReservationConfirmationReactor {
        private final IEventLog eventLog;

        public ReservationConfirmationReactor(IEventLog eventLog) {
            this.eventLog = eventLog;
        }

        public void bookReserved(BookReserved event, EventContext context) {
            var sourceId = context.getEventSourceId();
            var scope = ConcurrencyScopeBuilderJavaBridge.withSequenceNumber(
                new ConcurrencyScopeBuilder().withEventSourceId(), context.getSequenceNumber()).build();
            // Submit the scoped batch explicitly instead of returning it from the handler.
            var results = EventSequenceJavaBridge.appendMany(
                eventLog, List.of(new EventForEventSourceId(sourceId, new ReservationConfirmed(event.isbn()))),
                Map.of(sourceId, scope));
            if (!results.get(0).isSuccess()) {
                throw new IllegalStateException("Reservation confirmation was not appended");
            }
        }
    }
}
```
