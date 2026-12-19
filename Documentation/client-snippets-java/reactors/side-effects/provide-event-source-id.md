```java
import io.cratis.chronicle.eventSequences.EventForEventSourceId;
import io.cratis.chronicle.observation.OnceOnly;
import io.cratis.chronicle.observation.Reactor;

@Reactor
class WarehouseEventSourceReactor {
    private final String warehouseId;

    WarehouseEventSourceReactor(String warehouseId) {
        this.warehouseId = warehouseId;
    }

    @OnceOnly
    EventForEventSourceId bookReserved(SideEffectsBookReserved event) {
        return new EventForEventSourceId(warehouseId, new StockDecreased(event.isbn(), 1));
    }
}
```
