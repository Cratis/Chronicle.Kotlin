```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record ApiRequestCompleted(String endpoint, int statusCode, long durationMilliseconds) {}

class DecNotRewindablePerformanceMetric {
    public String timestamp = "";
}

class DecNotRewindablePerformanceMetricProjection implements IProjectionFor<DecNotRewindablePerformanceMetric> {
    @Override
    public void define(IProjectionBuilderFor<DecNotRewindablePerformanceMetric> builder) {
        builder
            .notRewindable()
            .autoMap()
            .from(ApiRequestCompleted.class, fb -> {
                fb.set("timestamp").toEventContextProperty("occurred");
            });
    }
}
```
