```java
import io.cratis.chronicle.events.EventType;

import java.time.Instant;

@EventType
record DecPassiveUserCreated(String name, String email) {}

@EventType
record DecPassiveUserUpdated(String name, String email) {}

@EventType
record DecPassiveUserLoggedIn(Instant loginTime) {}
```
