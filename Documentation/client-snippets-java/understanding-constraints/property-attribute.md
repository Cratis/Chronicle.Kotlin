```java
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;

@EventType
public record UserRegistered(@Unique(id = "UniqueEmail") String email, String displayName) {}
```
