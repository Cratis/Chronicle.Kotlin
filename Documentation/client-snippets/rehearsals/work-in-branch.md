```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.branches.BranchId
import io.cratis.chronicle.branches.BranchLease
import io.cratis.chronicle.branches.BranchName
import io.cratis.chronicle.branches.IBranch
import io.cratis.chronicle.eventSequences.branch
import io.cratis.chronicle.events.EventType
import java.math.BigDecimal
import java.time.Duration
import java.util.UUID

@EventType
data class RehearsalsSamplePriceChanged(val price: BigDecimal)

class RehearsalsSamplePriceSimulation(private val eventStore: IEventStore) {
    suspend fun simulate(simulationId: UUID, productId: String, price: BigDecimal): IBranch {
        val lease = BranchLease(duration = Duration.ofHours(4), gracePeriod = Duration.ofDays(1))
        val branch = eventStore.eventLog.branch(BranchName("Simulation"), BranchId(simulationId), lease, tags = listOf("pricing"))

        val simulation = branch.getEventStore()
        simulation.eventLog.append(productId, RehearsalsSamplePriceChanged(price))
        return branch
    }
}
```
