```java
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;

@EventType
record UserRegistered(@Unique(id = "UniqueEmail") String email, String displayName) {}

@EventType
record UserEmailChanged(@Unique(id = "UniqueEmail") String newEmail) {}
```
