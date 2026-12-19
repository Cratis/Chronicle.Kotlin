```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.EventSequence;
import io.cratis.chronicle.observation.Reducer;
import io.cratis.chronicle.readModels.ReadModel;

import java.time.Instant;
import java.util.UUID;

@EventType
record ReducersEventSequenceLogOrderPlaced(UUID orderId) {}

@ReadModel
record ReducersEventSequenceLocalOrderSummary(int orderCount, Instant lastOrderAt) {}

@Reducer
@EventSequence("event-log")
class ReducersEventSequenceLocalOrderSummaryReducer {
    ReducersEventSequenceLocalOrderSummary placed(
            ReducersEventSequenceLogOrderPlaced event,
            ReducersEventSequenceLocalOrderSummary current,
            EventContext context) {
        int count = current == null ? 0 : current.orderCount();
        return new ReducersEventSequenceLocalOrderSummary(count + 1, context.getOccurred());
    }
}
```
