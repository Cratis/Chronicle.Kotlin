```java
import io.cratis.chronicle.events.EventType;

// User stream events
@EventType
record UserCreated(String name, String email) {}

@EventType
record UserAssignedToGroup(String userId, String groupId) {}

// Group stream events
@EventType
record GroupCreated(String name, String description) {}

@EventType
record GroupRenamed(String newName) {}
```
