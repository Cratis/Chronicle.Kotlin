```java title="Aggregating an event does not map its other properties"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record WorkArrangementSet(String location) {}

@EventType
record CandidateSubmitted(String name, String location) {}

@ReadModel
@FromEvent(eventType = WorkArrangementSet.class)
record AggOnlyAssignmentSummary(
    // CandidateSubmitted is subscribed only to be counted, so its identically named
    // location is not auto-mapped over the value sourced from WorkArrangementSet.
    @SetFrom(propertyPath = "location", eventType = WorkArrangementSet.class)
    String location,

    @Count(eventType = CandidateSubmitted.class)
    int candidateCount
) {}
```
