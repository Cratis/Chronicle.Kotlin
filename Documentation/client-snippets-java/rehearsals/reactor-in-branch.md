```java
import io.cratis.chronicle.branches.RunsInBranch;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;
import java.math.BigDecimal;

@EventType
record QuoteRequested(BigDecimal amount) {}

@Reactor
@RunsInBranch(name = "Simulation")
class RehearsalsSampleQuoteCalculator {
    void quoteRequested(QuoteRequested event, EventContext context) {}
}
```
