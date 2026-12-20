```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Increment
import io.cratis.chronicle.readModels.ReadModel

@EventType
class UserLoggedIn

@ReadModel
@FromEvent(UserLoggedIn::class)
data class MbCountersUserStatistics(
    @Increment(UserLoggedIn::class)
    val loginCount: Int = 0
)
```
