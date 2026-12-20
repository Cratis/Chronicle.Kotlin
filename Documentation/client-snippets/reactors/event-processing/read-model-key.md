```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.IReadModelsService
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ReactorOrderLineOrderPlaced(val customerId: String)

@EventType
data class ReactorOrderLineAdded(val orderId: String)

@ReadModel
@FromEvent(ReactorOrderLineOrderPlaced::class)
data class ReactorOrder(val customerId: String = "")

@Reactor
class OrderLineProcessingReactor(
    private val readModels: IReadModelsService,
    private val processLine: (ReactorOrder) -> Unit
) {
    suspend fun orderLineAdded(event: ReactorOrderLineAdded) {
        // Look up the order explicitly: the line has a different event source ID.
        val order = checkNotNull(readModels.getInstanceByKey(ReactorOrder::class, event.orderId)) {
            "The order has not been projected yet"
        }
        processLine(order)
    }
}
```
