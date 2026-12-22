```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor
import io.cratis.chronicle.observation.Tag

@Tag("Notifications")
@Reactor
class TaggingOrderConfirmationReactor {
    fun on(event: OrderConfirmed) { }
}

@EventType
data class OrderConfirmed(val id: String = "")
```
