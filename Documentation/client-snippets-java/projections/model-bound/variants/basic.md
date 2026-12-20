```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.EntersOn;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.FromEventSourceId;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.VariantOf;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record IssueCreated(String title) {}

@EventType
record PullRequestCreated(String pullRequestUrl) {}

/**
 * Anchors the logical identity shared by every variant. It does not need to be a read model
 * itself, and it does not need a common supertype with any of the variants.
 */
class MbVariantWorkItem {}

@ReadModel
@VariantOf(identity = MbVariantWorkItem.class, key = "id")
@EntersOn(eventType = IssueCreated.class)
@FromEvent(eventType = IssueCreated.class)
class MbVariantBacklogItem {
    @FromEventSourceId
    public String id = "";

    @SetFrom(propertyPath = "title", eventType = IssueCreated.class)
    public String title = "";
}

@ReadModel
@VariantOf(identity = MbVariantWorkItem.class, key = "id")
@EntersOn(eventType = PullRequestCreated.class)
@FromEvent(eventType = PullRequestCreated.class)
class MbVariantPullRequestItem {
    @FromEventSourceId
    public String id = "";

    @SetFrom(propertyPath = "pullRequestUrl", eventType = PullRequestCreated.class)
    public String pullRequestUrl = "";
}
```
