```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.java.AppendOptionsBuilder;
import io.cratis.chronicle.java.EventLogJavaBridge;

@EventType
record OrderPlaced(double totalAmount) {}

class ReactorsFilteringMetadataExampleService {
    private final IEventLog eventLog;

    ReactorsFilteringMetadataExampleService(IEventLog eventLog) {
        this.eventLog = eventLog;
    }

    void placeOrder(String eventSourceId, double totalAmount) {
        EventLogJavaBridge.append(
            eventLog,
            eventSourceId,
            new OrderPlaced(totalAmount),
            new AppendOptionsBuilder()
                .tag("priority")
                .eventSourceType("order")
                .eventStreamType("fulfillment")
                .build());
    }
}
```
