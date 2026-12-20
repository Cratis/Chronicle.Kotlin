```java title="AutoMap with a join"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record EmployeeHired(String employeeName, String departmentId) {}

@EventType
record DepartmentRenamed(String departmentName) {}

class AutoMapEmployee {
    public String employeeName = "";
    public String departmentId = "";
    public String departmentName = "";
}

class AutoMapEmployeeProjection implements IProjectionFor<AutoMapEmployee> {
    @Override
    public void define(IProjectionBuilderFor<AutoMapEmployee> builder) {
        builder
            .from(EmployeeHired.class)
            .join(DepartmentRenamed.class, jb -> {
                jb.on("departmentId");
            });
    }
}
```
