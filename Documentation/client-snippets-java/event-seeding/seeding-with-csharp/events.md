```java
import io.cratis.chronicle.events.EventType;

@EventType
record UserRegistered(String email, String displayName) {}

@EventType
record EmailVerified(String email) {}

@EventType
record ProfileUpdated(String displayName) {}

@EventType
record OrderPlaced(String userId, double amount) {}
```
