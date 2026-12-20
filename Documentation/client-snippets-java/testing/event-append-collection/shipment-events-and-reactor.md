```java
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.EventLogJavaBridge;
import io.cratis.chronicle.observation.Reactor;

@Reactor
public class AppendCollectionShipmentReactor {
    @EventType
    public record OrderPlaced(String orderId) {}

    @EventType
    public record ShipmentScheduled(String orderId) {}

    private final IEventLog eventLog;

    public AppendCollectionShipmentReactor(IEventLog eventLog) {
        this.eventLog = eventLog;
    }

    public void onOrderPlaced(OrderPlaced event, EventContext context) {
        EventLogJavaBridge.append(eventLog, context.getEventSourceId(),
            new ShipmentScheduled(event.orderId()), null);
    }
}
```
