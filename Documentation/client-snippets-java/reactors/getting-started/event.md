```java
import io.cratis.chronicle.events.EventType;

@EventType
record OrderPlaced(String customerEmail, double totalAmount) {}
```
