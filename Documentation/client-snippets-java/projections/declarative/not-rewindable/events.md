```java
import io.cratis.chronicle.events.EventType;

@EventType
record UserActionRecorded(
    String userId,
    String actionType,
    String details) {}

@EventType
record SystemActivityRecorded(
    String componentName,
    String eventType,
    String data) {}
```
