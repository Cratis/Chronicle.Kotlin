```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.FromEventSourceId
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class MbSourceOrderPlaced(val customerName: String)

@ReadModel
@FromEvent(MbSourceOrderPlaced::class)
data class MbSourceOrderReference(
    @FromEventSourceId
    val source: String = ""
)
```
