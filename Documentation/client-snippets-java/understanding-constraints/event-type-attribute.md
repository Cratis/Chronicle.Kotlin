```java
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;

@EventType
@Unique
public record UcUserRegisteredOnce(String email, String displayName) {}
```
