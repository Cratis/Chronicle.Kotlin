```java
import io.cratis.chronicle.events.EventType;

@EventType
record EmployeeRegistered(String firstName, String lastName) {}
```
