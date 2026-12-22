```java title="Aggregating an event does not map its other properties"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record WorkArrangementSet(String location) {}

@EventType
record CandidateSubmitted(String name, String location) {}

class DeclAggAssignmentSummary {
    public String location = "";
    public int candidateCount = 0;
}

class DeclAggAssignmentProjection implements IProjectionFor<DeclAggAssignmentSummary> {
    @Override
    public void define(IProjectionBuilderFor<DeclAggAssignmentSummary> builder) {
        builder
            .from(WorkArrangementSet.class)
            .from(CandidateSubmitted.class, fb -> {
                fb.count("candidateCount");
            });
    }
}
```
