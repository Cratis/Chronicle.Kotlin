```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.branches
import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.RehearsalName
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import java.util.UUID

class RehearsalsSampleMerging(private val eventStore: IEventStore) {
    suspend fun acceptSimulation(simulationId: UUID, accepted: List<EventSequenceNumber>) {
        val branch = eventStore.branches.get(BranchName("Simulation"), BranchId(simulationId))
        branch!!.merge(accepted)
    }

    suspend fun promoteStaging() = eventStore.branches.mergeRehearsal(RehearsalName("Staging"))
}
```
