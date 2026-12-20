```kotlin title="Convention-based FromAll attribute"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromAll
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ProductRenamed(val name: String, val version: Int)

@EventType
data class ProductPriceChanged(val price: Double, val version: Int)

@ReadModel
@FromEvent(ProductRenamed::class)
@FromEvent(ProductPriceChanged::class)
data class ProductVersionFromAllConvention(
    val name: String = "",
    val price: Double = 0.0,

    @FromAll
    val version: Int = 0
)
```
