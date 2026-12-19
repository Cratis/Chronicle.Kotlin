```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.java.BlockingEventStore;
import io.cratis.chronicle.observation.Reactor;

@Reactor
public class ScenariosReactStockKeepingExplicit {
    private final BlockingEventStore eventStore;

    public ScenariosReactStockKeepingExplicit(IEventStore eventStore) {
        this.eventStore = new BlockingEventStore(eventStore);
    }

    public void bookReserved(ScenariosReactBookReserved event, EventContext context) {
        var result = eventStore.getEventLog().append(
            context.getEventSourceId(), new ScenariosReactStockDecreased(event.isbn(), 1));

        if (!result.isSuccess()) {
            throw new IllegalStateException("Stock could not be decreased for ISBN " + event.isbn());
        }
    }
}
```
