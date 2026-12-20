```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ChildrenFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWithJoin
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class FeatureActivated(val featureId: String, val name: String)

@EventType
data class FeatureDeactivated(val featureId: String)

@ReadModel
@FromEvent(FeatureActivated::class)
data class MbChildrenRemovedSubscription(
    @ChildrenFrom(FeatureActivated::class, key = "featureId", identifiedBy = "featureId")
    @RemovedWithJoin(FeatureDeactivated::class, key = "featureId")
    val features: List<MbChildrenRemovedFeature> = emptyList()
)

data class MbChildrenRemovedFeature(
    val featureId: String = "",

    @SetFrom("name", FeatureActivated::class)
    val name: String = ""
)
```
