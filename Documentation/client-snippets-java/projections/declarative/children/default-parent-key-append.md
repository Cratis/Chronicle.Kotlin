```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.EventLogJavaBridge;

@EventType
record UserAdded(String userId, String role) {}

class GroupMembershipWithDefaultParentKey {
    private final EventStore eventStore;

    GroupMembershipWithDefaultParentKey(EventStore eventStore) {
        this.eventStore = eventStore;
    }

    void addUserToGroup(String groupId, String userId, String role) {
        EventLogJavaBridge.append(eventStore.getEventLog(), groupId, new UserAdded(userId, role), null);
    }
}
```
