```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;

@EventType
record BookReserved(String isbn) {}

@EventType
record StockCheckRequested(String isbn) {}

@EventType
record StockDecreased(String isbn, int quantity) {}

@EventType
record StockLevelChecked(String isbn, int available) {}

@Reactor
class WarehouseReactor {
    // Return the event directly - it is appended to the event log using the EventSourceId from
    // the incoming event.
    StockDecreased bookReserved(BookReserved event, EventContext context) {
        return new StockDecreased(event.isbn(), 1);
    }

    StockLevelChecked stockCheckRequested(StockCheckRequested event, EventContext context) {
        int available = fetchCurrentStock(event.isbn());
        return new StockLevelChecked(event.isbn(), available);
    }

    private int fetchCurrentStock(String isbn) {
        return 0;
    }
}
```
