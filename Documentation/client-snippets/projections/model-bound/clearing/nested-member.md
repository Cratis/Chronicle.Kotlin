```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Nested
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetValue
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ContractSigned(val title: String, val noticeGiven: String)

@EventType
data class NoticeWithdrawn(val placeholder: Boolean = true)

@EventType
data class ContractEnded(val placeholder: Boolean = true)

@EventType
data class EmployeeHired(val placeholder: Boolean = true)

@FromEvent(ContractSigned::class)
@ClearWith(ContractEnded::class)
data class MbClearingContract(
    @SetFrom("title", ContractSigned::class)
    val title: String = "",

    // Clears this property of the nested object; the object itself stays.
    @SetFrom("noticeGiven", ContractSigned::class)
    @SetValue(NoticeWithdrawn::class, clear = true)
    val noticeGiven: String? = null
)

// The Kotlin client only recognizes a model-bound read model once it carries at least one root
// @FromEvent - MbClearingContract's own @FromEvent above still drives the nested object.
@ReadModel
@FromEvent(EmployeeHired::class)
data class MbClearingEmployee(
    @Nested
    val contract: MbClearingContract? = null
)
```
