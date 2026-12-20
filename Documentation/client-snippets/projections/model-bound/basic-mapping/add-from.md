```kotlin title="Add from an event"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.AddFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AccountOpened(val initialBalance: Double)

@EventType
data class DepositMade(val amount: Double)

@ReadModel
@FromEvent(AccountOpened::class)
@FromEvent(DepositMade::class)
data class DepositAccount(
    @SetFrom("initialBalance", AccountOpened::class)
    @AddFrom(DepositMade::class, "amount")
    val balance: Double = 0.0
)
```
