```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.EntersOn
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.FromEventSourceId
import io.cratis.chronicle.projections.GlobalFor
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.VariantOf
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class IssueCreated(val title: String)

@EventType
data class PullRequestCreated(val pullRequestUrl: String)

@EventType
data class TitleChanged(val title: String)

class MbVariantSharedWorkItem

@ReadModel
@VariantOf(MbVariantSharedWorkItem::class, key = "id")
@EntersOn(IssueCreated::class)
@FromEvent(IssueCreated::class)
data class MbVariantSharedBacklogItem(
    @FromEventSourceId
    val id: String = "",
    val title: String = ""
)

@ReadModel
@VariantOf(MbVariantSharedWorkItem::class, key = "id")
@EntersOn(PullRequestCreated::class)
@FromEvent(PullRequestCreated::class)
data class MbVariantSharedPullRequestItem(
    @FromEventSourceId
    val id: String = "",
    val title: String = "",

    @SetFrom("pullRequestUrl", PullRequestCreated::class)
    val pullRequestUrl: String = ""
)

/**
 * Declares a mapping every variant of MbVariantSharedWorkItem shares. Every variant must have a
 * title member - one that does not is a declaration error, not a silently skipped mapping.
 */
@GlobalFor(MbVariantSharedWorkItem::class)
@FromEvent(TitleChanged::class)
data class MbVariantSharedHandlers(
    @SetFrom("title", TitleChanged::class)
    val title: String = ""
)
```
