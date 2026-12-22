```kotlin title="Aggregating an event does not map its other properties"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class WorkArrangementSet(val location: String)

@EventType
data class CandidateSubmitted(val name: String, val location: String)

data class DeclAggAssignmentSummary(val location: String = "", val candidateCount: Int = 0)

class DeclAggAssignmentProjection : IProjectionFor<DeclAggAssignmentSummary> {
    override fun define(builder: IProjectionBuilderFor<DeclAggAssignmentSummary>) {
        builder
            .from(WorkArrangementSet::class)
            .from(CandidateSubmitted::class) {
                it.count(DeclAggAssignmentSummary::candidateCount)
            }
    }
}
```
