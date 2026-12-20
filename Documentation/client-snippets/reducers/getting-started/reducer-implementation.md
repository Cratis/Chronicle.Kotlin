```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reducer
import java.time.Instant

@EventType
data class OrderCreated(val orderId: String)

@EventType
data class ItemAddedToOrder(val price: Double, val quantity: Int)

@EventType
data class ItemRemovedFromOrder(val price: Double, val quantity: Int)

@Reducer
class ReducersGettingStartedOrderSummaryReducer {
    fun created(event: OrderCreated): ReducersGettingStartedOrderSummary =
        ReducersGettingStartedOrderSummary(
            orderId = event.orderId,
            totalAmount = 0.0,
            itemCount = 0,
            lastUpdated = Instant.now()
        )

    fun itemAdded(
        event: ItemAddedToOrder,
        current: ReducersGettingStartedOrderSummary?
    ): ReducersGettingStartedOrderSummary? {
        if (current == null) return null // Skip if order not created yet

        return current.copy(
            totalAmount = current.totalAmount + (event.price * event.quantity),
            itemCount = current.itemCount + event.quantity,
            lastUpdated = Instant.now()
        )
    }

    fun itemRemoved(
        event: ItemRemovedFromOrder,
        current: ReducersGettingStartedOrderSummary?
    ): ReducersGettingStartedOrderSummary? {
        if (current == null) return null // Skip if order not created yet

        return current.copy(
            totalAmount = current.totalAmount - (event.price * event.quantity),
            itemCount = current.itemCount - event.quantity,
            lastUpdated = Instant.now()
        )
    }
}
```
