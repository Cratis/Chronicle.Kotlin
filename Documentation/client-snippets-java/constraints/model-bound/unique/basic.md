```java
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;

@EventType
record ProjectCreated(@Unique String name, String description) {}
```
