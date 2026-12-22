```java
import io.cratis.chronicle.compliance.Pii;
import io.cratis.chronicle.events.EventType;

@EventType
record BookRegistered(String title, String isbn) {}

@EventType
record BookBorrowed(@Pii String memberName) {}

@EventType
record BookReturned() {}
```
