```kotlin
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.observation.OnceOnly
import io.cratis.chronicle.observation.Reactor

@Reactor
class WarehouseEventSourceReactor(private val warehouseId: String) {
    @OnceOnly
    fun bookReserved(event: SideEffectsBookReserved) =
        EventForEventSourceId(warehouseId, StockDecreased(event.isbn, 1))
}
```
