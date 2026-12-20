```java
import io.cratis.chronicle.events.EventType;

import java.time.Instant;
import java.util.List;

@EventType
record UserRegistered(String username, String email) {}

@EventType
record UserJoinedGroup(String userId, String groupId, String role) {}

@EventType
record UserLeftGroup(String userId, String groupId) {}

@EventType
record GroupCreated(String groupName, String groupType) {}

@EventType
record GroupDisbanded() {}

@EventType
record DeveloperOnboarded(String name, List<String> skills) {}

@EventType
record DeveloperAssignedToProject(
    String developerId,
    String projectId,
    String role,
    int allocation
) {}

@EventType
record DeveloperUnassignedFromProject(String developerId, String projectId) {}

@EventType
record ProjectInitiated(String projectName, String priority, Instant deadline) {}

@EventType
record ProjectCancelled() {}

@EventType
record ProjectCompleted() {}
```
