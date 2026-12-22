```kotlin
import io.cratis.chronicle.events.EventType

data class ModelingEventsOrderId(val value: String)
data class ModelingEventsMoney(val amount: Double, val currency: String)

// Alternative model: a nullable discount means "sometimes there's a discount, sometimes not".
object WithNullableDiscount {
    @EventType
    data class OrderPlaced(
        val id: ModelingEventsOrderId,
        val total: ModelingEventsMoney,
        val discount: ModelingEventsMoney?
    )
}

// Two facts
@EventType
data class OrderPlaced(val id: ModelingEventsOrderId, val total: ModelingEventsMoney)

@EventType
data class DiscountApplied(val id: ModelingEventsOrderId, val amount: ModelingEventsMoney)
```
