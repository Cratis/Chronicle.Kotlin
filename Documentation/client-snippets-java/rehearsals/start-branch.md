```java
import io.cratis.chronicle.branches.BranchId;
import io.cratis.chronicle.branches.BranchLease;
import io.cratis.chronicle.branches.BranchName;
import io.cratis.chronicle.java.BlockingBranch;
import io.cratis.chronicle.java.BlockingEventStore;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

class RehearsalsSampleSimulation {
    private final BlockingEventStore eventStore;

    RehearsalsSampleSimulation(BlockingEventStore eventStore) {
        this.eventStore = eventStore;
    }

    BlockingBranch start(UUID simulationId) {
        var lease = new BranchLease(Duration.ofDays(2), Duration.ofDays(7));
        return eventStore.getBranches().start(new BranchName("Simulation"), new BranchId(simulationId), lease, List.of("what-if"));
    }

    void keepAlive(UUID simulationId) {
        var branch = eventStore.getBranches().get(new BranchName("Simulation"), new BranchId(simulationId));
        if (branch != null && branch.getStatus().isOpen()) {
            branch.renew();
        }
    }
}
```
