```kotlin title="Fluent FromAll mapping"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.time.Instant

@EventType
data class InventoryRegistered(val productName: String)

@EventType
data class InventoryAdjusted(val quantity: Int)

data class InventoryStatusFromAll(
    val productName: String = "",
    val lastUpdated: Instant = Instant.EPOCH
)

class InventoryStatusFromAllProjection : IProjectionFor<InventoryStatusFromAll> {
    override fun define(builder: IProjectionBuilderFor<InventoryStatusFromAll>) {
        builder
            .from(InventoryRegistered::class)
            .from(InventoryAdjusted::class)
            .fromAll { it.set(InventoryStatusFromAll::lastUpdated).toEventContextProperty("occurred") }
    }
}
```
