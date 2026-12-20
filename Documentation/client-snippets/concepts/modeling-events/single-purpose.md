```kotlin
import io.cratis.chronicle.events.EventType

data class ModelingEventsCustomerName(val value: String)
data class ModelingEventsEmail(val value: String)
data class ModelingEventsDeactivationReason(val value: String)
data class ModelingEventsCustomerAddress(val street: String, val city: String)

// One event trying to be everything — consumers must guess what changed
@EventType
data class CustomerUpdated(
    val name: ModelingEventsCustomerName?,
    val address: ModelingEventsCustomerAddress?,
    val email: ModelingEventsEmail?,
    val deactivated: Boolean?
)

// Distinct facts — each consumer subscribes to exactly what it cares about
@EventType
data class CustomerRenamed(val name: ModelingEventsCustomerName)

@EventType
data class CustomerAddressChanged(val address: ModelingEventsCustomerAddress)

@EventType
data class CustomerDeactivated(val reason: ModelingEventsDeactivationReason)
```
