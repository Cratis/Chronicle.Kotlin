```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ValueRecorded(String data) {}

// No @EventSequence needed — an observer with no event sequence specified observes the event log.
@ReadModel
@FromEvent(eventType = ValueRecorded.class)
record MbEventSeqLocalSnapshot(
    @SetFrom(propertyPath = "data", eventType = ValueRecorded.class)
    String data
) {}
```
