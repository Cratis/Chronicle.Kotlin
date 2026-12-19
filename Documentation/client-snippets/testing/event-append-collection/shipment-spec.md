```kotlin
import io.cratis.chronicle.eventSequences.IEventLog
import java.util.UUID
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

// Use the same kernel-backed log injected into the registered, running shipment reactor.
suspend fun assertShipmentAppend(eventLog: IEventLog) = withTimeout(5_000) {
    val orderId = UUID.randomUUID().toString()
    val appends = async(start = CoroutineStart.UNDISPATCHED) {
        eventLog.appendOperations
            .filter { batch -> batch.any { it.context.eventSourceId == orderId } }
            .take(2)
            .toList()
            .flatten()
    }
    assertTrue(eventLog.append(orderId, AppendCollectionOrderPlaced(orderId)).isSuccess)

    val recorded = appends.await()
    assertEquals(AppendCollectionOrderPlaced(orderId), recorded.single { it.event is AppendCollectionOrderPlaced }.event)
    val shipment = recorded.single { it.event is AppendCollectionShipmentScheduled }
    assertEquals(AppendCollectionShipmentScheduled(orderId), shipment.event)
    assertTrue(shipment.result.isSuccess)
    assertTrue(shipment.result.sequenceNumber.isActualValue)
}
```
