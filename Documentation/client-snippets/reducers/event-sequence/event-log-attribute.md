```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.EventSequence
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.ReadModel
import java.time.Instant
import java.util.UUID

@EventType
data class ReducersEventSequenceLogOrderPlaced(val orderId: UUID)

@ReadModel
data class ReducersEventSequenceLocalOrderSummary(val orderCount: Int, val lastOrderAt: Instant)

@Reducer
@EventSequence("event-log")
class ReducersEventSequenceLocalOrderSummaryReducer {
    fun placed(
        event: ReducersEventSequenceLogOrderPlaced,
        current: ReducersEventSequenceLocalOrderSummary?,
        context: EventContext
    ) = ReducersEventSequenceLocalOrderSummary((current?.orderCount ?: 0) + 1, context.occurred)
}
```
