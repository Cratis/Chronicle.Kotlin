```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class OrderOpened(val orderId: String)

@EventType
data class ItemAdded(val amount: Double)

@EventType
data class OrderClosed(val reason: String)

@ReadModel
data class ReducersSignaturesOrder(
    val orderId: String = "",
    val total: Double = 0.0,
    val closedAt: String = ""
)

@Reducer
class ReducersSignaturesOrderReducer {
    // (event) - the state so far is not needed
    fun opened(event: OrderOpened) =
        ReducersSignaturesOrder(orderId = event.orderId)

    // (event, current) - current is null until the first event for an event source
    fun itemAdded(event: ItemAdded, current: ReducersSignaturesOrder?) =
        current?.copy(total = current.total + event.amount)

    // (event, current, context) - context carries the event's metadata
    fun closed(
        event: OrderClosed,
        current: ReducersSignaturesOrder?,
        context: EventContext
    ) = current?.copy(closedAt = context.occurred.toString())
}
```
