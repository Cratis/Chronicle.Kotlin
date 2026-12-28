```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

data class WeeklyKey(val weekYear: Int = 0, val week: Int = 0)

data class WeeklySummary(val id: WeeklyKey = WeeklyKey())

@EventType
class WeeklyActivityRecorded

class WeeklySummaryProjection : IProjectionFor<WeeklySummary> {
    override fun define(builder: IProjectionBuilderFor<WeeklySummary>) {
        builder.from(WeeklyActivityRecorded::class) { activity ->
            activity.usingCompositeKey { key ->
                // The kernel evaluates the path: Occurred.Week is the ISO 8601 week number (1-53).
                key.toEventContextProperty("Year", "Occurred.Year")
                    .toEventContextProperty("Week", "Occurred.Week")
            }
        }
    }
}
```
