```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.java.EventTypesServiceJavaBridge;
import io.cratis.chronicle.java.ReactorsServiceJavaBridge;
import kotlinx.coroutines.Job;

class AppendCollectionShipmentContext {
    // The fixture waits for reactor readiness and cancels the job at teardown.
    static Job register(IEventStore store) {
        EventTypesServiceJavaBridge.register(store.getEventTypes(),
            AppendCollectionShipmentReactor.AppendCollectionOrderPlaced.class,
            AppendCollectionShipmentReactor.AppendCollectionShipmentScheduled.class);
        return ReactorsServiceJavaBridge.register(store.getReactors(),
            new AppendCollectionShipmentReactor(store.getEventLog()));
    }
}
```
