```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.java.BlockingEventStore;

class TrialCancellation {
    private final BlockingEventStore store;

    TrialCancellation(IEventStore store) {
        this.store = new BlockingEventStore(store);
    }

    boolean cancel(String vesselId) {
        var result = store.getEventLog().cancelScheduledAppend("trial:" + vesselId);

        // Cancelled now or earlier: the event is guaranteed never to be appended by this schedule.
        // Delivered or delivering: it is too late.
        return result.isCancelled();
    }
}
```
