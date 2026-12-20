```kotlin title="AutoMap with a join"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class EmployeeHired(val employeeName: String, val departmentId: String)

@EventType
data class DepartmentRenamed(val departmentName: String)

data class AutoMapEmployee(
    val employeeName: String = "",
    val departmentId: String = "",
    val departmentName: String = ""
)

class AutoMapEmployeeProjection : IProjectionFor<AutoMapEmployee> {
    override fun define(builder: IProjectionBuilderFor<AutoMapEmployee>) {
        builder
            .from(EmployeeHired::class)
            .join(DepartmentRenamed::class) {
                it.on(AutoMapEmployee::departmentId)
            }
    }
}
```
