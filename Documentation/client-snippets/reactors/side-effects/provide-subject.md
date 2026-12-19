```kotlin
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.observation.Reactor

@Reactor
class OrderReactor(private val userId: String) {
    fun bookReserved(event: SideEffectsBookReserved, context: EventContext) =
        EventForEventSourceId(
            eventSourceId = context.eventSourceId,
            event = StockDecreased(event.isbn, 1),
            subject = userId
        )
}
```
