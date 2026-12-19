```java
import java.util.UUID;

class EventSourceIdConversionExamples {
    // Java append calls take a String event source ID.
    static String fromUuid(UUID id) {
        return id.toString();
    }

    static String fromNaturalKey() {
        return "order-42";
    }

    static String generate() {
        return UUID.randomUUID().toString();
    }
}
```
