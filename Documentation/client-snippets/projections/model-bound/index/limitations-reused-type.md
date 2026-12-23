```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class ScopedAddressOrderPlaced(val customerName: String)

@EventType
data class ScopedAddressProductRegistered(val name: String)

data class ScopedAddress(val name: String = "")

data class ScopedAddressOrder(
    val billingAddress: ScopedAddress? = null,
    val shippingAddress: ScopedAddress? = null
)

class ScopedAddressOrderProjection : IProjectionFor<ScopedAddressOrder> {
    override fun define(builder: IProjectionBuilderFor<ScopedAddressOrder>) {
        builder
            .from(ScopedAddressOrderPlaced::class)
            // The same ScopedAddress type carries a different mapping in each nested scope.
            .nested(ScopedAddressOrder::billingAddress, ScopedAddress::class) { nested ->
                nested.from(ScopedAddressOrderPlaced::class) { it.set(ScopedAddress::name).toProperty("customerName") }
            }
            .nested(ScopedAddressOrder::shippingAddress, ScopedAddress::class) { nested ->
                nested.from(ScopedAddressProductRegistered::class) { it.set(ScopedAddress::name).toProperty("name") }
            }
    }
}
```
