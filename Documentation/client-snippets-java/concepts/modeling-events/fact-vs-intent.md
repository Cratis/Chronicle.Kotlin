```java
import io.cratis.chronicle.events.EventType;

record ModelingEventsAddress(String street, String city) {}

// A fact that happened
@EventType
record AddressChanged(ModelingEventsAddress address) {}

// An intent is a command, not an event.
record UpdateAddress(ModelingEventsAddress address) {}
```
