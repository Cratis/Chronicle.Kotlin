```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.time.Instant;
import java.util.List;

@EventType
record DecEventContextActivityPerformed(String activityId, String activityType) {}

record DecEventContextActivityLogEntry(String activityId, Instant timestamp, long sequenceNumber) {}

record DecEventContextUserWithActivityLog(List<DecEventContextActivityLogEntry> activityLog) {}

class DecEventContextUserActivityLogProjection implements IProjectionFor<DecEventContextUserWithActivityLog> {
    @Override
    public void define(IProjectionBuilderFor<DecEventContextUserWithActivityLog> builder) {
        builder.children("activityLog", DecEventContextActivityLogEntry.class, log -> {
            log.identifiedBy("activityId").from(DecEventContextActivityPerformed.class, activity -> {
                activity.usingKey("activityId");
                activity.set("timestamp").toEventContextProperty("occurred");
                activity.set("sequenceNumber").toEventContextProperty("sequenceNumber");
            });
        });
    }
}
```
