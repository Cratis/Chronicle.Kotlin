```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AccountOpened(val name: String)

@EventType
data class AccountClosed(val accountId: String)

@ReadModel
@FromEvent(AccountOpened::class)
@RemovedWith(AccountClosed::class, key = "accountId")
data class MbRemovalWithKeyAccount(
    @SetFrom("name", AccountOpened::class)
    val name: String = ""
)
```
