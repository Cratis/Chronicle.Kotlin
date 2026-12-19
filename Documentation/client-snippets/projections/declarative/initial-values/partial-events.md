```kotlin title="Defaults for fields events do not set"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.time.Instant

@EventType
data class InitialValuesStockReceived(val quantity: Int)

@EventType
data class InitialValuesStockReserved(val quantity: Int)

data class InitialValuesInventoryItem(
    val currentStock: Int = 0,
    val reservedStock: Int = 0,
    val lastUpdated: Instant = Instant.EPOCH,
    val minimumLevel: Int = 10,
    val maximumLevel: Int = 1000,
    val reorderPoint: Int = 20
)

class InitialValuesInventoryProjection : IProjectionFor<InitialValuesInventoryItem> {
    override fun define(builder: IProjectionBuilderFor<InitialValuesInventoryItem>) {
        builder
            .from(InitialValuesStockReceived::class) {
                it.add(InitialValuesInventoryItem::currentStock).with("quantity")
                it.set(InitialValuesInventoryItem::lastUpdated).toEventContextProperty("occurred")
            }
            .from(InitialValuesStockReserved::class) {
                it.add(InitialValuesInventoryItem::reservedStock).with("quantity")
                it.set(InitialValuesInventoryItem::lastUpdated).toEventContextProperty("occurred")
            }
    }
}
```
