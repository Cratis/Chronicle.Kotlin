```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.BatchContext
import io.cratis.chronicle.observation.EventBatch
import io.cratis.chronicle.observation.Observes
import io.cratis.chronicle.observation.Reducer

@EventType
data class AccountOpened(val owner: String)

@EventType
data class MoneyDeposited(val amount: Double)

@EventType
data class MoneyWithdrawn(val amount: Double)

data class BatchAccount(val owner: String, val balance: Double)

@Reducer
class BatchAccountReducer {
    @Observes(AccountOpened::class)
    @Observes(MoneyDeposited::class)
    @Observes(MoneyWithdrawn::class)
    fun reduce(events: EventBatch, current: BatchAccount?, context: BatchContext): BatchAccount? =
        events.fold(current) { account, e ->
            when (val event = e.event) {
                is AccountOpened -> BatchAccount(event.owner, 0.0)
                is MoneyDeposited -> account?.copy(balance = account.balance + event.amount)
                is MoneyWithdrawn -> account?.copy(balance = account.balance - event.amount)
                else -> account
            }
        }
}
```
