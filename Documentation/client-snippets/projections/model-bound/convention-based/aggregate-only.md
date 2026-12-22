```kotlin title="Aggregating an event does not map its other properties"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.Count
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class WorkArrangementSet(val location: String)

@EventType
data class CandidateSubmitted(val name: String, val location: String)

@ReadModel
@FromEvent(WorkArrangementSet::class)
data class AggOnlyAssignmentSummary(
    // CandidateSubmitted is subscribed only to be counted, so its identically named
    // location is not auto-mapped over the value sourced from WorkArrangementSet.
    @SetFrom("location", WorkArrangementSet::class)
    val location: String = "",

    @Count(CandidateSubmitted::class)
    val candidateCount: Int = 0
)
```
