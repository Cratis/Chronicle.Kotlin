```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Projection
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class StableIdentityAccountOpened(val name: String)

// Before a rename, this read model was Accounts.AccountInfo.
// Keep its previous projection ID while renaming the Kotlin type.
@Projection(id = "Accounts.AccountInfo")
@ReadModel
@FromEvent(StableIdentityAccountOpened::class)
data class StableIdentityRenamedAccountInfo(val name: String = "")
```
