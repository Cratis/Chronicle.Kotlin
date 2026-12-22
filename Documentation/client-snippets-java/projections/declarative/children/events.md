```java title="Child lifecycle events"
import io.cratis.chronicle.events.EventType;

@EventType
record GroupCreated(String name, String description) {}

@EventType
record UserAddedToGroup(String userId, String role) {}

@EventType
record UserRoleChanged(String userId, String role) {}

@EventType
record UserRemovedFromGroup(String userId) {}
```
