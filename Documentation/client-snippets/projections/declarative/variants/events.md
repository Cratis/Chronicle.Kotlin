```kotlin
import io.cratis.chronicle.events.EventType

@EventType
data class IssueCreated(val title: String)

@EventType
data class PullRequestCreated(val pullRequestUrl: String)
```
