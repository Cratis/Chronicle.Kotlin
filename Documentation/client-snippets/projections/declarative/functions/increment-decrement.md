```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class ItemAdded(val name: String)

@EventType
data class ItemRemoved(val name: String)

data class DecFunctionsInventory(val quantity: Int = 0)

class DecFunctionsInventoryProjection : IProjectionFor<DecFunctionsInventory> {
    override fun define(builder: IProjectionBuilderFor<DecFunctionsInventory>) {
        builder
            .autoMap()
            .from(ItemAdded::class) {
                it.increment(DecFunctionsInventory::quantity)
            }
            .from(ItemRemoved::class) {
                it.decrement(DecFunctionsInventory::quantity)
            }
    }
}
```
