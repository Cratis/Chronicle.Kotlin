```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.Count
import io.cratis.chronicle.projections.Decrement
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Increment
import io.cratis.chronicle.readModels.ReadModel

@EventType
class OrderPlaced

@EventType
class UserLoggedIn

@EventType
class UserLoggedOut

@EventType
class ErrorOccurred

@ReadModel
@FromEvent(OrderPlaced::class)
@FromEvent(UserLoggedIn::class)
@FromEvent(UserLoggedOut::class)
@FromEvent(ErrorOccurred::class)
data class MbConstantKeySystemMetrics(
    @Count(OrderPlaced::class, constantKey = "metrics")
    val totalOrders: Int = 0,

    @Increment(UserLoggedIn::class, constantKey = "metrics")
    @Decrement(UserLoggedOut::class, constantKey = "metrics")
    val activeSessions: Int = 0,

    @Count(ErrorOccurred::class, constantKey = "metrics")
    val totalErrors: Int = 0
)
```
