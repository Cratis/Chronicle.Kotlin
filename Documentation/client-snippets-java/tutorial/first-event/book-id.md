```java
import io.cratis.chronicle.concepts.EventSourceId;
import java.util.UUID;

public record BookId(String value) implements EventSourceId {
    public static BookId newId() {
        return new BookId(UUID.randomUUID().toString());
    }
}
```
