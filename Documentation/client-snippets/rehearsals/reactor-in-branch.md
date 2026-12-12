```kotlin
import io.cratis.chronicle.branches.RunsInBranch
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor
import java.math.BigDecimal

@EventType
data class RehearsalsSampleQuoteRequested(val amount: BigDecimal)

@Reactor
@RunsInBranch("Simulation")
class RehearsalsSampleQuoteCalculator {
    fun quoteRequested(event: RehearsalsSampleQuoteRequested, context: EventContext) {}
}
```
