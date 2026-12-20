```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor
import io.cratis.chronicle.observation.Tag

@Tag("Notifications", "Customer", "Email")
@Reactor
class TaggingCustomerNotificationReactor {
    fun on(event: CustomerRegistered) { }
}

@EventType
data class CustomerRegistered(val id: String = "")
```
