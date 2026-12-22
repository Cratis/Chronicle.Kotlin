```kotlin title="Exclude a single property from convention mapping"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.NoAutoMap
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class WorkArrangementSet(val location: String, val workMode: Int)

@EventType
data class CandidateSubmitted(val name: String, val location: String)

@ReadModel
@FromEvent(WorkArrangementSet::class)
data class NoAutoMapAssignmentSummary(
    // location is sourced only from WorkArrangementSet. CandidateSubmitted is
    // value-mapped (for candidateName) and also carries a location; @NoAutoMap stops that location
    // from being auto-mapped over the explicit value, while every other property keeps mapping.
    @SetFrom("location", WorkArrangementSet::class)
    @NoAutoMap
    val location: String = "",

    @SetFrom("name", CandidateSubmitted::class)
    val candidateName: String = ""
)
```
