```kotlin title="Child lifecycle events"
import io.cratis.chronicle.events.EventType

@EventType
data class GroupCreated(val name: String, val description: String)

@EventType
data class UserAddedToGroup(val userId: String, val role: String)

@EventType
data class UserRoleChanged(val userId: String, val role: String)

@EventType
data class UserRemovedFromGroup(val userId: String)
```
