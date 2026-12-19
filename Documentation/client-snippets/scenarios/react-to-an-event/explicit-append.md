```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.observation.Reactor

class ScenariosReactStockCouldNotBeDecreased(isbn: String) :
    RuntimeException("Stock could not be decreased for ISBN $isbn")

@Reactor
class ScenariosReactStockKeepingExplicit(private val eventStore: IEventStore) {
    suspend fun bookReserved(event: ScenariosReactBookReserved, context: EventContext) {
        val result = eventStore.eventLog.append(context.eventSourceId, ScenariosReactStockDecreased(event.isbn, 1))
        if (!result.isSuccess) throw ScenariosReactStockCouldNotBeDecreased(event.isbn)
    }
}
```
