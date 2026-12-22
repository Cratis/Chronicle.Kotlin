```kotlin
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class OrderPlaced(val orderId: String)

@EventType
data class ShipmentScheduled(val orderId: String)

@Reactor
class AppendCollectionShipmentReactor(private val eventLog: IEventLog) {
    suspend fun onOrderPlaced(event: OrderPlaced, context: EventContext) {
        check(eventLog.append(context.eventSourceId, ShipmentScheduled(event.orderId)).isSuccess)
    }
}
```
