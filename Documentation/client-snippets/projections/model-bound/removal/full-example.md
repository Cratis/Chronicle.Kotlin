```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel
import java.math.BigDecimal

@EventType
data class ShoppingCartCreated(val customerName: String)

@EventType
data class ItemAddedToCart(val itemId: String, val productName: String, val price: BigDecimal)

@EventType
data class ItemRemovedFromCart(val cartId: String, val itemId: String)

@EventType
class CartCheckedOut

@EventType
class CartAbandoned

@ReadModel
@FromEvent(ShoppingCartCreated::class)
@RemovedWith(CartCheckedOut::class)
@RemovedWith(CartAbandoned::class)
data class MbRemovalFullShoppingCart(
    @SetFrom("customerName", eventType = ShoppingCartCreated::class)
    val customer: String = "",
    // Put single-item removal on the collection rather than on the child type.
    @ChildrenFrom(ItemAddedToCart::class, key = "itemId", identifiedBy = "itemId")
    @RemovedWith(ItemRemovedFromCart::class, key = "itemId", parentKey = "cartId")
    val items: List<MbRemovalFullCartItem> = emptyList()
)

data class MbRemovalFullCartItem(
    val itemId: String = "",
    @SetFrom("productName", eventType = ItemAddedToCart::class)
    val product: String = "",
    val price: BigDecimal = BigDecimal.ZERO
)
```
