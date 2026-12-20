```kotlin title="Declarative projection with every-event metadata"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class InventoryRegistered(val productName: String)

@EventType
data class InventoryAdjusted(val quantity: Int)

data class InventoryStatusDeclarativeFromEvery(
    val productName: String = "",
    val lastUpdated: String = ""
)

class InventoryStatusDeclarativeProjection : IProjectionFor<InventoryStatusDeclarativeFromEvery> {
    override fun define(builder: IProjectionBuilderFor<InventoryStatusDeclarativeFromEvery>) {
        builder
            .from(InventoryRegistered::class)
            .from(InventoryAdjusted::class)
            .fromEvery { it ->
                it.set(InventoryStatusDeclarativeFromEvery::lastUpdated).toEventContextProperty("occurred")
            }
    }
}
```
