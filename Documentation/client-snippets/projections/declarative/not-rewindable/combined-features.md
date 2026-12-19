```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import io.cratis.chronicle.projections.Projection
import io.cratis.chronicle.readModels.Passive
import java.time.Instant

@EventType
data class DecNotRewindableOrderReceived(val orderId: String)

@EventType
data class DecNotRewindableOrderProcessing(val orderId: String)

@EventType
data class DecNotRewindableOrderCompleted(val orderId: String)

@Passive
data class DecNotRewindableOrderStatus(val status: String, val lastUpdatedAt: Instant)

@Projection(eventSequence = "order-processing")
class DecNotRewindableRealTimeOrderStatusProjection : IProjectionFor<DecNotRewindableOrderStatus> {
    override fun define(builder: IProjectionBuilderFor<DecNotRewindableOrderStatus>) {
        builder
            .notRewindable()
            .fromEvery { it.set(DecNotRewindableOrderStatus::lastUpdatedAt).toEventContextProperty("occurred") }
            .from(DecNotRewindableOrderReceived::class) { it.set(DecNotRewindableOrderStatus::status).toValue("RECEIVED") }
            .from(DecNotRewindableOrderProcessing::class) { it.set(DecNotRewindableOrderStatus::status).toValue("PROCESSING") }
            .from(DecNotRewindableOrderCompleted::class) { it.set(DecNotRewindableOrderStatus::status).toValue("COMPLETED") }
    }
}
```
