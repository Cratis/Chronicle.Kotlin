```java
import io.cratis.chronicle.branches.BranchId;
import io.cratis.chronicle.branches.BranchName;
import io.cratis.chronicle.branches.RehearsalName;
import io.cratis.chronicle.java.BlockingEventStore;
import java.util.List;
import java.util.UUID;

class RehearsalsSampleMerging {
    private final BlockingEventStore eventStore;

    RehearsalsSampleMerging(BlockingEventStore eventStore) {
        this.eventStore = eventStore;
    }

    void acceptSimulation(UUID simulationId, List<Long> accepted) {
        var branch = eventStore.getBranches().get(new BranchName("Simulation"), new BranchId(simulationId));
        branch.merge(accepted);
    }

    void promoteStaging() {
        eventStore.getBranches().mergeRehearsal(new RehearsalName("Staging"));
    }
}
```
