```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class EmployeeAssigned(val groupId: String, val departmentId: String, val locationId: String)

@EventType
data class GroupCreated(val name: String)

@EventType
data class DepartmentCreated(val name: String)

@EventType
data class LocationUpdated(val address: String)

data class DecJoinsMultipleEmployeeSummary(
    val groupId: String? = null,
    val groupName: String? = null,
    val departmentId: String? = null,
    val departmentName: String? = null,
    val locationId: String? = null,
    val locationAddress: String? = null
)

class DecJoinsMultipleEmployeeSummaryProjection : IProjectionFor<DecJoinsMultipleEmployeeSummary> {
    override fun define(builder: IProjectionBuilderFor<DecJoinsMultipleEmployeeSummary>) {
        builder
            .from(EmployeeAssigned::class)
            .join(GroupCreated::class) { it.on(DecJoinsMultipleEmployeeSummary::groupId) }
            .join(DepartmentCreated::class) { it.on(DecJoinsMultipleEmployeeSummary::departmentId) }
            .join(LocationUpdated::class) { it.on(DecJoinsMultipleEmployeeSummary::locationId) }
    }
}
```
