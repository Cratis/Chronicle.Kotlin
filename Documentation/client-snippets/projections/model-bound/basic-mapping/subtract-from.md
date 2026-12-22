```kotlin title="Subtract from an event"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.AddFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SubtractFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AccountOpened(val initialBalance: Double)

@EventType
data class DepositMade(val amount: Double)

@EventType
data class WithdrawalMade(val amount: Double)

@ReadModel
@FromEvent(AccountOpened::class)
@FromEvent(DepositMade::class)
@FromEvent(WithdrawalMade::class)
data class BalanceAccount(
    @SetFrom("initialBalance", AccountOpened::class)
    @AddFrom(DepositMade::class, "amount")
    @SubtractFrom(WithdrawalMade::class, "amount")
    val balance: Double = 0.0
)
```
