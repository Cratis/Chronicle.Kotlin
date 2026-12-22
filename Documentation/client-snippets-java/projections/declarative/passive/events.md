```java
import io.cratis.chronicle.events.EventType;

import java.time.Instant;

@EventType
record UserCreated(String name, String email) {}

@EventType
record UserUpdated(String name, String email) {}

@EventType
record UserLoggedIn(Instant loginTime) {}
```
