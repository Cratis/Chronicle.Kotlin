```java
import io.cratis.chronicle.eventSequences.EventForEventSourceId;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.observation.Reactor;

@Reactor
class TenantReactor {
    private final String tenantId;

    TenantReactor(String tenantId) {
        this.tenantId = tenantId;
    }

    EventForEventSourceId bookReserved(SideEffectsBookReserved event, EventContext context) {
        return new EventForEventSourceId(context.getEventSourceId(), new StockDecreased(event.isbn(), 1), null, tenantId);
    }
}
```
