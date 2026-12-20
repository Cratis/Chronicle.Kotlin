```java
import io.cratis.chronicle.events.EventType;

@EventType
record EmployeeRegistered(ComplianceClientPersonName name, String department) {
}

// also encrypted
@EventType
record EmployeeNameChanged(ComplianceClientPersonName newName) {
}
```
