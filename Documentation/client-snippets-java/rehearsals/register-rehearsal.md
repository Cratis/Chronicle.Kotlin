```java
import io.cratis.chronicle.branches.RehearsalName;
import io.cratis.chronicle.java.BlockingEventStore;

class RehearsalsSampleRegistration {
    private final BlockingEventStore eventStore;

    RehearsalsSampleRegistration(BlockingEventStore eventStore) {
        this.eventStore = eventStore;
    }

    void register() {
        eventStore.getBranches().registerRehearsal(new RehearsalName("Staging"), false);
    }
}
```
