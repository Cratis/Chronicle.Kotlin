```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class BookReserved(val isbn: String)

@EventType
data class StockCheckRequested(val isbn: String)

@EventType
data class StockDecreased(val isbn: String, val quantity: Int)

@EventType
data class StockLevelChecked(val isbn: String, val available: Int)

@Reactor
class WarehouseReactor {
    // Return the event directly - it is appended to the event log using the EventSourceId from
    // the incoming event.
    fun bookReserved(event: BookReserved, context: EventContext) =
        StockDecreased(event.isbn, 1)

    // A handler may suspend before returning its side-effect event.
    suspend fun stockCheckRequested(event: StockCheckRequested, context: EventContext): StockLevelChecked {
        val available = fetchCurrentStock(event.isbn)
        return StockLevelChecked(event.isbn, available)
    }

    private suspend fun fetchCurrentStock(isbn: String): Int = 0
}
```
