```java
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;

@EventType
@Unique
record UserRegistered(String email, String displayName) {}
```
