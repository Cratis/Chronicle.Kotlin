```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.java.BlockingEventStore;

class DecPassiveUserService {
    private final BlockingEventStore eventStore;

    DecPassiveUserService(IEventStore eventStore) {
        this.eventStore = new BlockingEventStore(eventStore);
    }

    DecPassiveUserSummary getUserSummary(String userId) {
        return eventStore.getReadModels().getInstanceByKey(DecPassiveUserSummary.class, userId);
    }
}
```
