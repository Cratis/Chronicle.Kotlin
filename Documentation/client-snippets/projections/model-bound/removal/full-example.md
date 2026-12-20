```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel
import java.math.BigDecimal

@EventType
data class MbRemovalFullShoppingCartCreated(val customerName: String)

@EventType
data class MbRemovalFullItemAddedToCart(val itemId: String, val productName: String, val price: BigDecimal)

@EventType
data class MbRemovalFullItemRemovedFromCart(val cartId: String, val itemId: String)

@EventType
class MbRemovalFullCartCheckedOut

@EventType
class MbRemovalFullCartAbandoned

@ReadModel
@FromEvent(MbRemovalFullShoppingCartCreated::class)
@RemovedWith(MbRemovalFullCartCheckedOut::class)
@RemovedWith(MbRemovalFullCartAbandoned::class)
data class MbRemovalFullShoppingCart(
    @SetFrom("customerName", eventType = MbRemovalFullShoppingCartCreated::class)
    val customer: String = "",
    // Put single-item removal on the collection rather than on the child type.
    @ChildrenFrom(MbRemovalFullItemAddedToCart::class, key = "itemId", identifiedBy = "itemId")
    @RemovedWith(MbRemovalFullItemRemovedFromCart::class, key = "itemId", parentKey = "cartId")
    val items: List<MbRemovalFullCartItem> = emptyList()
)

data class MbRemovalFullCartItem(
    val itemId: String = "",
    @SetFrom("productName", eventType = MbRemovalFullItemAddedToCart::class)
    val product: String = "",
    val price: BigDecimal = BigDecimal.ZERO
)
```
