```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import io.cratis.chronicle.projections.Projection

@EventType
data class PackageCreated(val packageId: String)

@EventType
data class PackageShipped(val packageId: String, val shippedAt: String)

@EventType
data class PackageDelivered(val packageId: String, val deliveredAt: String)

data class DecFromEventSequenceShipping(
    val packageId: String = "",
    val shippedAt: String? = null,
    val deliveredAt: String? = null
)

// Projection for order management events
@Projection(eventSequence = "order-management")
class DecFromEventSequenceMultiOrderProjection : IProjectionFor<DecFromEventSequenceOrder> {
    override fun define(builder: IProjectionBuilderFor<DecFromEventSequenceOrder>) {
        builder
            .from(OrderCreated::class)
            .from(OrderUpdated::class)
            .from(OrderShipped::class)
    }
}

// Projection for shipping events from a different sequence
@Projection(eventSequence = "shipping-management")
class DecFromEventSequenceShippingProjection : IProjectionFor<DecFromEventSequenceShipping> {
    override fun define(builder: IProjectionBuilderFor<DecFromEventSequenceShipping>) {
        builder
            .from(PackageCreated::class)
            .from(PackageShipped::class)
            .from(PackageDelivered::class)
    }
}
```
