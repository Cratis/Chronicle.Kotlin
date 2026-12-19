```kotlin
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class AppendCollectionOrderPlaced(val orderId: String)

@EventType
data class AppendCollectionShipmentScheduled(val orderId: String)

@Reactor
class AppendCollectionShipmentReactor(private val eventLog: IEventLog) {
    suspend fun onOrderPlaced(event: AppendCollectionOrderPlaced, context: EventContext) {
        check(eventLog.append(context.eventSourceId, AppendCollectionShipmentScheduled(event.orderId)).isSuccess)
    }
}
```
