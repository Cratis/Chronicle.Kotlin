```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.Decrement
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Increment
import io.cratis.chronicle.readModels.ReadModel

@EventType
class UserConnected

@EventType
class UserDisconnected

@ReadModel
@FromEvent(UserConnected::class)
@FromEvent(UserDisconnected::class)
data class MbCountersServerStatistics(
    @Increment(UserConnected::class)
    @Decrement(UserDisconnected::class)
    val activeConnections: Int = 0
)
```
