```java
import io.cratis.chronicle.eventSequences.EventForEventSourceId;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.observation.OnceOnly;
import io.cratis.chronicle.observation.Reactor;

@Reactor
class WarehouseMetadataReactor {
    @OnceOnly
    EventForEventSourceId bookReserved(SideEffectsBookReserved event, EventContext context) {
        return new EventForEventSourceId(
            context.getEventSourceId(), new StockDecreased(event.isbn(), 1), "warehouse", null, "product");
    }
}
```
