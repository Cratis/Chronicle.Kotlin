```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.EntersOn
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.FromEventSourceId
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.VariantOf
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class PullRequestCreated(val pullRequestUrl: String)

@EventType
data class BuildCompleted(val buildStatus: String)

class MbVariantUpdatingWorkItem

/**
 * buildStatus is mapped from BuildCompleted - an event that is NOT this variant's
 * entering event, so it is automatically reclassified into an update-only join. It can bring an
 * already-active instance up to date, but it can never create one on its own.
 */
@ReadModel
@VariantOf(MbVariantUpdatingWorkItem::class, key = "id")
@EntersOn(PullRequestCreated::class)
@FromEvent(PullRequestCreated::class)
@FromEvent(BuildCompleted::class)
data class MbVariantUpdatingPullRequestItem(
    @FromEventSourceId
    val id: String = "",

    @SetFrom("pullRequestUrl", PullRequestCreated::class)
    val pullRequestUrl: String = "",

    @SetFrom("buildStatus", BuildCompleted::class)
    val buildStatus: String = ""
)
```
