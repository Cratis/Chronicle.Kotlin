```java
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.EventLogJavaBridge;
import io.cratis.chronicle.observation.Reactor;

@Reactor
public class AppendCollectionShipmentReactor {
    @EventType
    public record AppendCollectionOrderPlaced(String orderId) {}

    @EventType
    public record AppendCollectionShipmentScheduled(String orderId) {}

    private final IEventLog eventLog;

    public AppendCollectionShipmentReactor(IEventLog eventLog) {
        this.eventLog = eventLog;
    }

    public void onOrderPlaced(AppendCollectionOrderPlaced event, EventContext context) {
        EventLogJavaBridge.append(eventLog, context.getEventSourceId(),
            new AppendCollectionShipmentScheduled(event.orderId()), null);
    }
}
```
