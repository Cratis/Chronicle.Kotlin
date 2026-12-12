```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.branches
import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchLease
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.IBranch
import java.time.Duration
import java.util.UUID

class RehearsalsSampleSimulation(private val eventStore: IEventStore) {
    suspend fun start(simulationId: UUID): IBranch {
        val lease = BranchLease(duration = Duration.ofDays(2), gracePeriod = Duration.ofDays(7))
        return eventStore.branches.start(BranchName("Simulation"), BranchId(simulationId), lease, tags = listOf("what-if"))
    }

    suspend fun keepAlive(simulationId: UUID) {
        val branch = eventStore.branches.get(BranchName("Simulation"), BranchId(simulationId))
        if (branch != null && branch.status.isOpen) {
            branch.renew()
        }
    }
}
```
