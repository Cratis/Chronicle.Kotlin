```java
import io.cratis.chronicle.events.EventType;

@EventType
record IssueCreated(String title) {}

@EventType
record PullRequestCreated(String pullRequestUrl) {}
```
