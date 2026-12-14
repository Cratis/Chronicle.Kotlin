```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.eventSequences.EventForEventSourceId;
import io.cratis.chronicle.eventSequences.ScheduledAppendsNotSupported;
import io.cratis.chronicle.eventSequences.ScheduledEvent;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.BlockingEventStore;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@EventType
record TrialGrantedWithEnd(long days) {}

@EventType
record TrialExpiredWithEnd(String endsAt) {}

class TrialGrantService {
    private final BlockingEventStore store;

    TrialGrantService(IEventStore store) {
        this.store = new BlockingEventStore(store);
    }

    boolean grantTrialWithEnd(String vesselId, long days) {
        var endsAt = Instant.now().plus(Duration.ofDays(days));

        try {
            // Both are committed together: nothing is appended or scheduled unless this succeeds.
            var result = store.getEventLog().appendManyWithSchedules(
                List.of(new EventForEventSourceId(vesselId, new TrialGrantedWithEnd(days))),
                // The key comes from the business meaning. Granting again replaces the pending end.
                List.of(new ScheduledEvent("trial:" + vesselId, endsAt, new EventForEventSourceId(vesselId, new TrialExpiredWithEnd(endsAt.toString())))));
            return result.isSuccess();
        } catch (ScheduledAppendsNotSupported e) {
            // The connected kernel is too old; nothing was sent.
            return false;
        }
    }
}
```
