```java title="Nested object events"
import io.cratis.chronicle.events.EventType;

@EventType
record SliceCreated(String name) {}

@EventType
record CommandSet(String name, String schema) {}

@EventType
record CommandCleared() {}
```
