```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reducer;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record MetricRecorded(double value) {}

@EventType
record ReadingRecorded(double value) {}

@ReadModel
record EventProcessingAsyncStats(double total) {
    EventProcessingAsyncStats() {
        this(0.0);
    }
}

// Java reducer methods are never suspending - they run on the observation thread directly, so
// there is no separate "async" shape to opt into. Await I/O with whatever blocking or
// CompletableFuture-based client your dependency exposes.
@Reducer
class EventProcessingAsyncStatsReducer {
    EventProcessingAsyncStats recorded(MetricRecorded event, EventProcessingAsyncStats current) {
        double total = current == null ? 0.0 : current.total();
        return new EventProcessingAsyncStats(total + event.value());
    }

    EventProcessingAsyncStats recordedWithContext(
            ReadingRecorded event,
            EventProcessingAsyncStats current,
            EventContext context) {
        double total = current == null ? 0.0 : current.total();
        return new EventProcessingAsyncStats(total + event.value());
    }
}
```
