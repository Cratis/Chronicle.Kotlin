```java title="Exclude a single property from convention mapping"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.NoAutoMap;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record WorkArrangementSet(String location, int workMode) {}

@EventType
record CandidateSubmitted(String name, String location) {}

@ReadModel
@FromEvent(eventType = WorkArrangementSet.class)
record NoAutoMapAssignmentSummary(
    // location is sourced only from WorkArrangementSet. CandidateSubmitted is
    // value-mapped (for candidateName) and also carries a location; @NoAutoMap stops that location
    // from being auto-mapped over the explicit value, while every other property keeps mapping.
    @SetFrom(propertyPath = "location", eventType = WorkArrangementSet.class)
    @NoAutoMap
    String location,

    @SetFrom(propertyPath = "name", eventType = CandidateSubmitted.class)
    String candidateName
) {}
```
