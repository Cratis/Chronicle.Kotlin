```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.java.ConstraintsServiceJavaBridge;
import io.cratis.chronicle.java.EventTypesServiceJavaBridge;
import io.cratis.chronicle.java.ReactorsServiceJavaBridge;
import kotlinx.coroutines.Job;

class AppendCollectionViolationContext {
    // The fixture waits for reactor readiness and cancels the job at teardown.
    static Job register(IEventStore store) {
        EventTypesServiceJavaBridge.register(store.getEventTypes(),
            AppendCollectionUniqueValueReactor.AppendCollectionUniqueValueRecorded.class,
            AppendCollectionUniqueValueReactor.AppendCollectionUniqueValueFollowUp.class);
        ConstraintsServiceJavaBridge.register(store.getConstraints(),
            new AppendCollectionUniqueValueReactor.UniqueValueFollowUpConstraint());
        return ReactorsServiceJavaBridge.register(store.getReactors(),
            new AppendCollectionUniqueValueReactor(store.getEventLog()));
    }
}
```
