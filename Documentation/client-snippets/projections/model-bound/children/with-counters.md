```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.Decrement
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Increment
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ItemAddedToCart(
    val itemId: String,
    val productName: String,
    val price: Double,
    val initialQuantity: Int
)

@EventType
data class QuantityIncreased(val itemId: String)

@EventType
data class QuantityDecreased(val itemId: String)

@ReadModel
@FromEvent(ItemAddedToCart::class)
data class MbChildrenCountersShoppingCart(
    @ChildrenFrom(ItemAddedToCart::class, key = "itemId", identifiedBy = "itemId")
    @ChildrenFrom(QuantityIncreased::class, key = "itemId", identifiedBy = "itemId")
    @ChildrenFrom(QuantityDecreased::class, key = "itemId", identifiedBy = "itemId")
    val items: List<MbChildrenCountersCartItem> = emptyList()
)

// Child type with its own projection attributes
data class MbChildrenCountersCartItem(
    val itemId: String = "",

    @SetFrom("productName", ItemAddedToCart::class)
    val productName: String = "",

    @SetFrom("price", ItemAddedToCart::class)
    val price: Double = 0.0,

    @SetFrom("initialQuantity", ItemAddedToCart::class)
    @Increment(QuantityIncreased::class)
    @Decrement(QuantityDecreased::class)
    val quantity: Int = 0
)
```
