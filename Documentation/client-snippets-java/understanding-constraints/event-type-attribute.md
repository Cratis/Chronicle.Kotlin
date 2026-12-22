```java
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;

@EventType
@Unique
public record UserRegistered(String email, String displayName) {}
```
