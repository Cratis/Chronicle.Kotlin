```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.AddFrom
import io.cratis.chronicle.projections.Count
import io.cratis.chronicle.projections.Decrement
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Increment
import io.cratis.chronicle.projections.SubtractFrom
import io.cratis.chronicle.readModels.ReadModel
import java.time.Instant

// Events
@EventType
data class UserLoggedIn(val timestamp: Instant)

@EventType
data class UserLoggedOut(val timestamp: Instant)

@EventType
data class PurchaseMade(val amount: Double)

@EventType
data class RefundIssued(val amount: Double)

// Read Model
@ReadModel
@FromEvent(UserLoggedIn::class)
@FromEvent(UserLoggedOut::class)
@FromEvent(PurchaseMade::class)
@FromEvent(RefundIssued::class)
data class MbCountersUserActivity(
    // Track login/logout counts
    @Count(UserLoggedIn::class)
    val totalLogins: Int = 0,

    @Count(UserLoggedOut::class)
    val totalLogouts: Int = 0,

    // Track active sessions
    @Increment(UserLoggedIn::class)
    @Decrement(UserLoggedOut::class)
    val activeSessions: Int = 0,

    // Track transaction counts
    @Count(PurchaseMade::class)
    val purchaseCount: Int = 0,

    @Count(RefundIssued::class)
    val refundCount: Int = 0,

    // Track transaction values
    @AddFrom(PurchaseMade::class, "amount")
    @SubtractFrom(RefundIssued::class, "amount")
    val netSpent: Double = 0.0
)
```
