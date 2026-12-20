```java
import io.cratis.chronicle.events.EventType;

@EventType
record UserCreated(String name, String email, String createdAt) {}
```
