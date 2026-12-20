```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class BookReserved(val isbn: String)

@EventType
data class StockDecreased(val isbn: String, val quantity: Int)

@EventType
data class LowStockDetected(val isbn: String)

@Reactor
class InventoryReactor {
    // Return a List to append several events in one handler call.
    fun bookReserved(event: BookReserved, context: EventContext): List<Any> = listOf(
        StockDecreased(event.isbn, 1),
        LowStockDetected(event.isbn)
    )
}
```
