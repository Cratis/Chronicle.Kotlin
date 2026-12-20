```kotlin
import io.cratis.chronicle.events.EventType

data class ModelingEventsAddress(val street: String, val city: String)

// A fact that happened
@EventType
data class AddressChanged(val address: ModelingEventsAddress)

// An intent is a command, not an event.
data class UpdateAddress(val address: ModelingEventsAddress)
```
