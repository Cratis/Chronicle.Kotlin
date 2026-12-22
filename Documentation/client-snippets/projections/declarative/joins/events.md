```kotlin
import io.cratis.chronicle.events.EventType

// User stream events
@EventType
data class UserCreated(val name: String, val email: String)

@EventType
data class UserAssignedToGroup(val userId: String, val groupId: String)

// Group stream events
@EventType
data class GroupCreated(val name: String, val description: String)

@EventType
data class GroupRenamed(val newName: String)
```
