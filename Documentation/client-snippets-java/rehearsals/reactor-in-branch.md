```java
import io.cratis.chronicle.branches.RunsInBranch;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;
import java.math.BigDecimal;

@EventType
record RehearsalsSampleQuoteRequested(BigDecimal amount) {}

@Reactor
@RunsInBranch(name = "Simulation")
class RehearsalsSampleQuoteCalculator {
    void quoteRequested(RehearsalsSampleQuoteRequested event, EventContext context) {}
}
```
