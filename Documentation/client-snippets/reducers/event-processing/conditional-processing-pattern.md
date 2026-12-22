```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reducer
import io.cratis.chronicle.readModels.ReadModel
import java.util.UUID

@EventType
data class AccountOpened(val accountId: UUID)

@EventType
data class DepositMade(val amount: Double)

@EventType
class AccountClosed

@ReadModel
data class EventProcessingAccount(val accountId: UUID = UUID(0, 0), val balance: Double = 0.0, val isActive: Boolean = false)

@Reducer
class EventProcessingAccountReducer {
    fun opened(event: AccountOpened, current: EventProcessingAccount?, context: EventContext) =
        EventProcessingAccount(event.accountId, 0.0, true)

    fun depositMade(event: DepositMade, current: EventProcessingAccount?, context: EventContext): EventProcessingAccount? {
        // Skip if account doesn't exist or is not active
        if (current == null || !current.isActive) return current

        return current.copy(balance = current.balance + event.amount)
    }

    fun closed(event: AccountClosed, current: EventProcessingAccount?, context: EventContext): EventProcessingAccount? {
        if (current == null) return null

        return current.copy(isActive = false)
    }
}
```
