```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.eventSequences.IEventLog

@EventType
data class OrderPlaced(val totalAmount: Double)

class ReactorsFilteringMetadataExampleService(private val eventLog: IEventLog) {
    suspend fun placeOrder(eventSourceId: String, totalAmount: Double) =
        eventLog.append(
            eventSourceId,
            OrderPlaced(totalAmount),
            AppendOptions(
                tags = listOf("priority"),
                eventSourceType = "order",
                eventStreamType = "fulfillment"
            )
        )
}
```
