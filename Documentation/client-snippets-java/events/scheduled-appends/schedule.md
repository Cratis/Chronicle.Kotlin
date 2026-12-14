```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.eventSequences.ScheduleAppendResult;
import io.cratis.chronicle.eventSequences.ScheduleAppendStatus;
import io.cratis.chronicle.eventSequences.ScheduledAppendsNotSupported;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.BlockingEventStore;
import java.time.Duration;
import java.time.Instant;

@EventType
record TrialEnded(String endsAt) {}

class TrialService {
    private final BlockingEventStore store;

    TrialService(IEventStore store) {
        this.store = new BlockingEventStore(store);
    }

    void grantTrial(String vesselId, long days) {
        var endsAt = Instant.now().plus(Duration.ofDays(days));

        try {
            // The key comes from the business meaning. Granting again replaces the pending schedule.
            ScheduleAppendResult result = store.getEventLog().scheduleAppend("trial:" + vesselId, endsAt, vesselId, new TrialEnded(endsAt.toString()));

            if (result.getStatus() == ScheduleAppendStatus.REJECTED) {
                System.out.println(String.join(", ", result.getErrors()));
            }
        } catch (ScheduledAppendsNotSupported e) {
            // The connected kernel is too old; nothing was sent.
        }
    }
}
```
