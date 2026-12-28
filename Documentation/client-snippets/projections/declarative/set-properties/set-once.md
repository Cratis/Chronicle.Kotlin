```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.CausedByProperty
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor
import java.time.Instant

@EventType
data class DecSetOnceDocumentRevised(val title: String)

data class DecSetOnceDocument(
    val originalTitle: String = "",
    val title: String = "",
    val createdBy: String = "",
    val created: Instant? = null,
    val lastRevised: Instant? = null
)

class DecSetOnceDocumentProjection : IProjectionFor<DecSetOnceDocument> {
    override fun define(builder: IProjectionBuilderFor<DecSetOnceDocument>) {
        builder.from(DecSetOnceDocumentRevised::class) {
            it.setOnce(DecSetOnceDocument::originalTitle).toProperty("title")
                .set(DecSetOnceDocument::title).toProperty("title")
                .setOnce(DecSetOnceDocument::createdBy).toCausedBy(CausedByProperty.SUBJECT)
                .setOnce(DecSetOnceDocument::created).toEventContextProperty("occurred")
                .set(DecSetOnceDocument::lastRevised).toEventContextProperty("occurred")
        }
    }
}
```
