```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class OrderPlaced(
    val customerEmail: String,
    val totalAmount: Double
)
```
