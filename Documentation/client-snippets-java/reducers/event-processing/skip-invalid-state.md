```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reducer;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ItemAdded(double price) {}

@ReadModel
record EventProcessingSkipOrderSummary(double total) {
    EventProcessingSkipOrderSummary() {
        this(0.0);
    }
}

@Reducer
class EventProcessingSkipOrderSummaryReducer {
    EventProcessingSkipOrderSummary itemAdded(ItemAdded event, EventProcessingSkipOrderSummary current, EventContext context) {
        // Can't add items if order doesn't exist
        if (current == null) return null;

        return new EventProcessingSkipOrderSummary(current.total() + event.price());
    }
}
```
