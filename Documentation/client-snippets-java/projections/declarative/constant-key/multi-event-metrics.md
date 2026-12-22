```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record PageViewed(String pageUrl) {}

@EventType
record ButtonClicked(String buttonId) {}

@EventType
record FormSubmitted(String formId) {}

class DecConstantKeyEngagementMetrics {
    public int pageViews = 0;
    public int buttonClicks = 0;
    public int formSubmissions = 0;
}

class DecConstantKeyEngagementMetricsProjection implements IProjectionFor<DecConstantKeyEngagementMetrics> {
    @Override
    public void define(IProjectionBuilderFor<DecConstantKeyEngagementMetrics> builder) {
        builder
            .from(PageViewed.class, fb -> {
                fb.usingConstantKey("metrics");
                fb.count("pageViews");
            })
            .from(ButtonClicked.class, fb -> {
                fb.usingConstantKey("metrics");
                fb.count("buttonClicks");
            })
            .from(FormSubmitted.class, fb -> {
                fb.usingConstantKey("metrics");
                fb.count("formSubmissions");
            });
    }
}
```
