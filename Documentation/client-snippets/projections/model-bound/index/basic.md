```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class AccountOpened(
    val name: String,
    val initialBalance: Double
)

@ReadModel
@FromEvent(AccountOpened::class)
data class IndexAccountInfo(
    val name: String = "",

    @SetFrom("initialBalance")
    val balance: Double = 0.0
)
```
