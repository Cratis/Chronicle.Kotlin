```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class CustomerRegistered(val name: String, val address: String)

@EventType
data class AddressChanged(val address: String)
```
