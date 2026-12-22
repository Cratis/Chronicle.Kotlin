```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.EntersOn;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.FromEventSourceId;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.VariantOf;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record PullRequestCreated(String pullRequestUrl) {}

@EventType
record BuildCompleted(String buildStatus) {}

class MbVariantUpdatingWorkItem {}

/**
 * buildStatus is mapped from BuildCompleted - an event that is NOT this variant's
 * entering event, so it is automatically reclassified into an update-only join. It can bring an
 * already-active instance up to date, but it can never create one on its own.
 */
@ReadModel
@VariantOf(identity = MbVariantUpdatingWorkItem.class, key = "id")
@EntersOn(eventType = PullRequestCreated.class)
@FromEvent(eventType = PullRequestCreated.class)
@FromEvent(eventType = BuildCompleted.class)
class MbVariantUpdatingPullRequestItem {
    @FromEventSourceId
    public String id = "";

    @SetFrom(propertyPath = "pullRequestUrl", eventType = PullRequestCreated.class)
    public String pullRequestUrl = "";

    @SetFrom(propertyPath = "buildStatus", eventType = BuildCompleted.class)
    public String buildStatus = "";
}
```
