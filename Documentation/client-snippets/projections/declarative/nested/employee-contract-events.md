```kotlin title="Employee contract events"
import io.cratis.chronicle.events.EventType
import java.time.LocalDate

@EventType
data class EmployeeHired(val name: String, val department: String)

@EventType
data class ContractStarted(
    val contractId: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val type: String
)

@EventType
data class ContractExtended(val newEndDate: LocalDate)

@EventType
data class ContractEnded(val placeholder: Boolean = true)
```
