```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;

@EventType
record BookReserved(String isbn) {}

@EventType
record StockDecreased(String isbn, int quantity) {}

// Returning an event from a handler appends it as a side effect - against the event source that
// triggered the reactor - with no event log dependency in sight.
@Reactor
class ScenariosReactStockKeeping {
    StockDecreased bookReserved(BookReserved event, EventContext context) {
        return new StockDecreased(event.isbn(), 1);
    }
}
```
