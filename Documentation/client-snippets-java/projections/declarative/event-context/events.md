```java
import io.cratis.chronicle.events.EventType;

@EventType
record UserLoggedIn(String username) {}

@EventType
record UserPerformedAction(String userId, String actionType) {}
```
