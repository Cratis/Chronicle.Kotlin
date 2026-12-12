```java
import io.cratis.chronicle.branches.BranchId;
import io.cratis.chronicle.branches.BranchLease;
import io.cratis.chronicle.branches.BranchName;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.BlockingBranch;
import io.cratis.chronicle.java.BlockingEventStore;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@EventType
record RehearsalsSamplePriceChanged(BigDecimal price) {}

class RehearsalsSamplePriceSimulation {
    private final BlockingEventStore eventStore;

    RehearsalsSamplePriceSimulation(BlockingEventStore eventStore) {
        this.eventStore = eventStore;
    }

    BlockingBranch simulate(UUID simulationId, String productId, BigDecimal price) {
        var lease = new BranchLease(Duration.ofHours(4), Duration.ofDays(1));
        var branch = eventStore.getBranches().start(new BranchName("Simulation"), new BranchId(simulationId), lease, List.of("pricing"));

        var simulation = branch.getEventStore();
        simulation.getEventLog().append(productId, new RehearsalsSamplePriceChanged(price));
        return branch;
    }
}
```
