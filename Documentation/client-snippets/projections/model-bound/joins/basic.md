```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Join
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class OrderPlaced(val customerId: String, val amount: Double)

@EventType
data class CustomerCreated(val name: String)

@ReadModel
@FromEvent(OrderPlaced::class)
data class MbJoinsOrderSummary(
    @SetFrom("amount", OrderPlaced::class)
    val amount: Double = 0.0,

    @SetFrom("customerId", OrderPlaced::class)
    val customerId: String = "",

    @Join(CustomerCreated::class, on = "customerId", eventPropertyName = "name")
    val customerName: String = ""
)
```
