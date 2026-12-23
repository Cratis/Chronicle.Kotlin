```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetFromContext
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class MbSetOnceDocumentRevised(val title: String)

@ReadModel
@FromEvent(MbSetOnceDocumentRevised::class)
data class MbSetOnceDocument(
    @SetFrom("title", MbSetOnceDocumentRevised::class, setOnce = true)
    val originalTitle: String = "",

    @SetFrom("title", MbSetOnceDocumentRevised::class)
    val title: String = "",

    @SetFromContext(MbSetOnceDocumentRevised::class, contextProperty = "occurred", setOnce = true)
    val created: String = ""
)
```
