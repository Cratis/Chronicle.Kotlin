```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Join
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class OrderPlaced(val customerId: String)

@EventType
data class CustomerCreated(val name: String)

@EventType
data class CustomerUpdated(val email: String)

@EventType
data class ShippingAddressSet(val address: String)

@ReadModel
@FromEvent(OrderPlaced::class)
data class MbJoinsEnrichedOrder(
    @SetFrom("customerId", OrderPlaced::class)
    val customerId: String = "",

    @Join(CustomerCreated::class, on = "customerId")
    val customerName: String = "",

    @Join(CustomerUpdated::class, on = "customerId")
    val customerEmail: String = "",

    // ShippingAddressSet is raised on the order's own event source, so it joins on the
    // read model's own event source id rather than a separate correlating property.
    @Join(ShippingAddressSet::class)
    val shippingAddress: String = ""
)
```
