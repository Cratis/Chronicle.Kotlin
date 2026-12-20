```kotlin title="Multiple set mappings"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AccountOpened(
    val accountName: String
)

@EventType
data class AccountRenamed(
    val newName: String
)

@ReadModel
@FromEvent(AccountOpened::class)
@FromEvent(AccountRenamed::class)
data class RenameableAccount(
    @SetFrom("accountName", AccountOpened::class)
    @SetFrom("newName", AccountRenamed::class)
    val name: String = ""
)
```
