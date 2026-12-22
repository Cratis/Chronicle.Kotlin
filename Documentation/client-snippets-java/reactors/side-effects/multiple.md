```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;

import java.util.List;

@EventType
record BookReserved(String isbn) {}

@EventType
record StockDecreased(String isbn, int quantity) {}

@EventType
record LowStockDetected(String isbn) {}

@Reactor
class InventoryReactor {
    // Return a List to append several events in one handler call.
    List<Object> bookReserved(BookReserved event, EventContext context) {
        return List.of(
            new StockDecreased(event.isbn(), 1),
            new LowStockDetected(event.isbn()));
    }
}
```
