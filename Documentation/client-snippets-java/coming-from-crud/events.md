```java
import io.cratis.chronicle.events.EventType;

@EventType
record CustomerRegistered(String name, String address) {}

@EventType
record AddressChanged(String address) {}
```
