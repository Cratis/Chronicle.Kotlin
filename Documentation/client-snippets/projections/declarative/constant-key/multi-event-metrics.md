```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class PageViewed(val pageUrl: String)

@EventType
data class ButtonClicked(val buttonId: String)

@EventType
data class FormSubmitted(val formId: String)

data class DecConstantKeyEngagementMetrics(
    val pageViews: Int = 0,
    val buttonClicks: Int = 0,
    val formSubmissions: Int = 0
)

class DecConstantKeyEngagementMetricsProjection : IProjectionFor<DecConstantKeyEngagementMetrics> {
    override fun define(builder: IProjectionBuilderFor<DecConstantKeyEngagementMetrics>) {
        builder
            .from(PageViewed::class) {
                it.usingConstantKey("metrics")
                it.count(DecConstantKeyEngagementMetrics::pageViews)
            }
            .from(ButtonClicked::class) {
                it.usingConstantKey("metrics")
                it.count(DecConstantKeyEngagementMetrics::buttonClicks)
            }
            .from(FormSubmitted::class) {
                it.usingConstantKey("metrics")
                it.count(DecConstantKeyEngagementMetrics::formSubmissions)
            }
    }
}
```
