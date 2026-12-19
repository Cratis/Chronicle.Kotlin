```java
import io.cratis.chronicle.eventSequences.EventForEventSourceId;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.observation.Reactor;

import java.util.List;

@Reactor
class OrderReactor {
    private final String userId;

    OrderReactor(String userId) {
        this.userId = userId;
    }

    EventForEventSourceId bookReserved(SideEffectsBookReserved event, EventContext context) {
        return new EventForEventSourceId(
            context.getEventSourceId(), new StockDecreased(event.isbn(), 1),
            null, null, null, List.of(), null, userId, List.of());
    }
}
```
