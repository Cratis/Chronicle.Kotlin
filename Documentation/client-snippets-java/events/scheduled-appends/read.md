```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.eventSequences.ScheduledAppendState;
import io.cratis.chronicle.java.BlockingEventStore;

class TrialReport {
    private final BlockingEventStore store;

    TrialReport(IEventStore store) {
        this.store = new BlockingEventStore(store);
    }

    void report(String vesselId) {
        var one = store.getEventLog().getScheduledAppend("trial:" + vesselId);
        if (one != null && one.getState() == ScheduledAppendState.FAILED) {
            System.out.println(one.getKey() + " failed after " + one.getAttempts() + " attempts: " + one.getLastError());
        }

        for (var schedule : store.getEventLog().getScheduledAppends(vesselId, ScheduledAppendState.PENDING, null)) {
            System.out.println(schedule.getKey() + " is due " + schedule.getDue());
        }
    }
}
```
