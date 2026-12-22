```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class OrderCreated(
    val orderNumber: String,
    val customerId: String,
    val totalAmount: Double
)

@EventType
data class OrderUpdated(
    val orderNumber: String,
    val newTotalAmount: Double
)

@EventType
data class OrderShipped(
    val orderNumber: String,
    val shippedAt: String
)
```
