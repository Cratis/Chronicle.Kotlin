```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.EventSequence;
import io.cratis.chronicle.observation.Reactor;

import java.time.Instant;
import java.util.UUID;
import java.util.function.BiConsumer;

@EventType
record OrderPlaced(UUID orderId) {}

@Reactor
@EventSequence("event-log")
class EventSequenceLocalAuditReactor {
    private final BiConsumer<UUID, Instant> writeAudit;

    EventSequenceLocalAuditReactor(BiConsumer<UUID, Instant> writeAudit) {
        this.writeAudit = writeAudit;
    }

    void orderPlaced(OrderPlaced event, EventContext context) {
        writeAudit.accept(event.orderId(), context.getOccurred());
    }
}
```
