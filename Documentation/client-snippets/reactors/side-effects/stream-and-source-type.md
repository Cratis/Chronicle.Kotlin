```kotlin
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.observation.OnceOnly
import io.cratis.chronicle.observation.Reactor

@Reactor
class WarehouseMetadataReactor {
    @OnceOnly
    fun bookReserved(event: SideEffectsBookReserved, context: EventContext) =
        EventForEventSourceId(
            eventSourceId = context.eventSourceId,
            event = StockDecreased(event.isbn, 1),
            eventStreamType = "warehouse",
            eventSourceType = "product"
        )
}
```
