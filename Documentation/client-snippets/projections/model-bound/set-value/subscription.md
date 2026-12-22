```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetValue
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class SubscriptionStarted(val placeholder: Boolean = true)

@EventType
data class SubscriptionPaused(val placeholder: Boolean = true)

@EventType
data class SubscriptionCanceled(val placeholder: Boolean = true)

@ReadModel
@FromEvent(SubscriptionStarted::class)
@FromEvent(SubscriptionPaused::class)
@FromEvent(SubscriptionCanceled::class)
data class MbSetValueSubscription(
    @SetValue(SubscriptionStarted::class, value = "active")
    @SetValue(SubscriptionPaused::class, value = "paused")
    @SetValue(SubscriptionCanceled::class, value = "canceled")
    val state: String = ""
)
```
