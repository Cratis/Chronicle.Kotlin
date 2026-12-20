```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class UserRegistered(val username: String, val email: String)

@EventType
data class UserJoinedGroup(val userId: String, val groupId: String, val role: String)

@EventType
data class UserLeftGroup(val userId: String, val groupId: String)

@EventType
data class GroupCreated(val groupName: String, val groupType: String)

@EventType
data class GroupDisbanded(val placeholder: Boolean = true)

@EventType
data class DeveloperOnboarded(val name: String, val skills: List<String>)

@EventType
data class DeveloperAssignedToProject(
    val developerId: String,
    val projectId: String,
    val role: String,
    val allocation: Int
)

@EventType
data class DeveloperUnassignedFromProject(val developerId: String, val projectId: String)

@EventType
data class ProjectInitiated(
    val projectName: String,
    val priority: String,
    val deadline: java.time.Instant
)

@EventType
data class ProjectCancelled(val placeholder: Boolean = true)

@EventType
data class ProjectCompleted(val placeholder: Boolean = true)
```
