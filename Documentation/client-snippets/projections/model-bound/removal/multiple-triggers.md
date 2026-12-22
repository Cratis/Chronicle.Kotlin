```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.RemovedWith
import io.cratis.chronicle.projections.RemovedWithJoin
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AccountOpened(val name: String)

@EventType
class AccountClosed

@EventType
data class AccountMerged(val sourceAccountId: String)

@EventType
class OrganizationClosed

@ReadModel
@FromEvent(AccountOpened::class)
@RemovedWith(AccountClosed::class)
@RemovedWith(AccountMerged::class, key = "sourceAccountId")
@RemovedWithJoin(OrganizationClosed::class)
data class MbRemovalMultipleAccount(
    @SetFrom("name", AccountOpened::class)
    val name: String = ""
)
```
