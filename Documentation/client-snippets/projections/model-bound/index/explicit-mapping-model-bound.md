```kotlin
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.readModels.ReadModel

@ReadModel
@FromEvent(AccountOpened::class)
data class IndexExplicitMbAccountInfo(
    @SetFrom("name", AccountOpened::class)
    val name: String = "",

    @SetFrom("initialBalance", AccountOpened::class)
    val balance: Double = 0.0
)
```
