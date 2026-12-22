```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record EmployeeAssigned(String groupId, String departmentId, String locationId) {}

@EventType
record GroupCreated(String name) {}

@EventType
record DepartmentCreated(String name) {}

@EventType
record LocationUpdated(String address) {}

class DecJoinsMultipleEmployeeSummary {
    public String groupId = null;
    public String groupName = null;
    public String departmentId = null;
    public String departmentName = null;
    public String locationId = null;
    public String locationAddress = null;
}

class DecJoinsMultipleEmployeeSummaryProjection implements IProjectionFor<DecJoinsMultipleEmployeeSummary> {
    @Override
    public void define(IProjectionBuilderFor<DecJoinsMultipleEmployeeSummary> builder) {
        builder
            .from(EmployeeAssigned.class)
            .join(GroupCreated.class, jb -> {
                jb.on("groupId");
            })
            .join(DepartmentCreated.class, jb -> {
                jb.on("departmentId");
            })
            .join(LocationUpdated.class, jb -> {
                jb.on("locationId");
            });
    }
}
```
