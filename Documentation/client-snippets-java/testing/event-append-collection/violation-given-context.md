```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.java.ConstraintsServiceJavaBridge;
import io.cratis.chronicle.java.EventTypesServiceJavaBridge;
import io.cratis.chronicle.java.ReactorsServiceJavaBridge;

class AppendCollectionViolationContext {
    static void verify(IEventStore store) throws Exception {
        EventTypesServiceJavaBridge.register(store.getEventTypes(),
            AppendCollectionUniqueValueReactor.ValueSubmitted.class,
            AppendCollectionUniqueValueReactor.ValueClaimed.class);
        ConstraintsServiceJavaBridge.register(store.getConstraints(),
            new AppendCollectionUniqueValueReactor.UniqueValueFollowUpConstraint());
        var job = ReactorsServiceJavaBridge.register(store.getReactors(),
            new AppendCollectionUniqueValueReactor(store.getEventLog()));
        try {
            AppendCollectionShipmentContext.awaitActive(store, "AppendCollectionUniqueValueReactor");
            AppendCollectionViolationSpec.assertFollowUpViolation(store.getEventLog());
        } finally {
            job.cancel(null);
        }
    }
}
```
