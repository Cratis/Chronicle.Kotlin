```kotlin title="Update an audit timestamp from every event"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.FromEvery
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class InventoryProductRegistered(val productName: String)

@EventType
data class InventoryItemsAdjusted(val quantity: Int)

@ReadModel
@FromEvent(InventoryProductRegistered::class)
@FromEvent(InventoryItemsAdjusted::class)
data class InventoryStatusFromEvery(
    val productName: String = "",

    @FromEvery(contextProperty = "occurred")
    val lastUpdated: String = ""
)
```
