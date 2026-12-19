```kotlin title="Composite key in a child collection"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.CompositeKeyBuilderFor
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class CompositeOrderCreatedForItems(val customerId: String, val orderNumber: String)

@EventType
data class CompositeItemAddedToOrder(
    val customerId: String,
    val orderNumber: String,
    val productId: String,
    val variant: String,
    val quantity: Int
)

data class CompositeItemKey(val productId: String, val variant: String)
data class CompositeOrderItem(val id: CompositeItemKey, val productId: String, val variant: String, val quantity: Int)
data class CompositeOrderWithItems(val id: CompositeOrderKey, val orderItems: List<CompositeOrderItem>)

class CompositeOrderItemsProjection : IProjectionFor<CompositeOrderWithItems> {
    override fun define(builder: IProjectionBuilderFor<CompositeOrderWithItems>) {
        val orderKey = CompositeKeyBuilderFor().apply {
            property("customerId", "customerId")
            property("orderNumber", "orderNumber")
        }.build()
        val itemKey = CompositeKeyBuilderFor().apply {
            property("productId", "productId")
            property("variant", "variant")
        }.build()

        builder
            .from(CompositeOrderCreatedForItems::class) { it.usingKey(orderKey) }
            .children(CompositeOrderWithItems::orderItems, CompositeOrderItem::class) { items ->
                items.identifiedBy("id")
                    .from(CompositeItemAddedToOrder::class) { it.usingParentKey(orderKey).usingKey(itemKey) }
            }
    }
}
```
