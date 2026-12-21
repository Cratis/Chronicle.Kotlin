```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

class WeeklyKey {
    public int weekYear = 0;
    public int week = 0;
}

class WeeklySummary {
    public WeeklyKey id = new WeeklyKey();
}

@EventType
class WeeklyActivityRecorded {}

class WeeklySummaryProjection implements IProjectionFor<WeeklySummary> {
    @Override
    public void define(IProjectionBuilderFor<WeeklySummary> builder) {
        builder.from(WeeklyActivityRecorded.class, activity -> {
            activity.usingCompositeKey(key -> {
                // The kernel evaluates the path: Occurred.Week is the ISO 8601 week number (1-53).
                key.toEventContextProperty("Year", "Occurred.Year").toEventContextProperty("Week", "Occurred.Week");
            });
        });
    }
}
```
