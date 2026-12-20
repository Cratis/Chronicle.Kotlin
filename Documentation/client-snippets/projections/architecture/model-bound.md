```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.Count
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ItemAdded(val category: String)

@ReadModel
@FromEvent(ItemAdded::class, key = "category")
data class ArchitectureModelBoundSummary(
    @Count(ItemAdded::class)
    val count: Int = 0
)
```
