```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AccountOpened(val name: String, val balance: Double)

@EventType
class AccountClosed

@ReadModel
@FromEvent(AccountOpened::class)
@RemovedWith(AccountClosed::class)
data class MbRemovalAccount(
    @SetFrom("name", AccountOpened::class)
    val name: String = "",

    @SetFrom("balance", AccountOpened::class)
    val balance: Double = 0.0
)
```
