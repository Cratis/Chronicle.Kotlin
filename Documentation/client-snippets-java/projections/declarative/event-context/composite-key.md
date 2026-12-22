```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.time.Instant;

@EventType
record UserActionRecorded(String userId, String actionType) {}

record DecEventContextEventLogKey(Instant date, long sequenceNumber) {}

record DecEventContextEventLogEntry(DecEventContextEventLogKey id, String actionType, String userId) {}

class DecEventContextEventLogProjection implements IProjectionFor<DecEventContextEventLogEntry> {
    @Override
    public void define(IProjectionBuilderFor<DecEventContextEventLogEntry> builder) {
        builder.from(UserActionRecorded.class, action -> {
            action.usingCompositeKey(key -> {
                key.toEventContextProperty("date", "Occurred").toEventContextProperty("sequenceNumber", "SequenceNumber");
            });
        });
    }
}
```
