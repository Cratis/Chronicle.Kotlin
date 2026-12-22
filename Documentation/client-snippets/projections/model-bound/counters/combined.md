```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.Count
import io.cratis.chronicle.projections.Decrement
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Increment
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ItemCreated(val name: String, val initialQuantity: Int)

@EventType
class ItemRestocked

@EventType
class ItemSold

@ReadModel
@FromEvent(ItemCreated::class)
@FromEvent(ItemRestocked::class)
@FromEvent(ItemSold::class)
data class MbCountersInventoryItem(
    @SetFrom("name", ItemCreated::class)
    val name: String = "",

    @SetFrom("initialQuantity", ItemCreated::class)
    @Increment(ItemRestocked::class)
    @Decrement(ItemSold::class)
    val quantity: Int = 0,

    @Count(ItemRestocked::class)
    val restockCount: Int = 0,

    @Count(ItemSold::class)
    val salesCount: Int = 0
)
```
