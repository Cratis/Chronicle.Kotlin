```java
import io.cratis.chronicle.constraints.RemoveConstraint;
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;

public class ConstraintsDeclarativeIndexDefining {
    // Use model-bound annotations to pair a uniqueness rule with its release event.
    @EventType
    public record ConstraintsDeclarativeIndexProjectCreated(@Unique(id = "UniqueProjectName") String name) {}

    @EventType
    @RemoveConstraint("UniqueProjectName")
    public record ConstraintsDeclarativeIndexProjectRemoved() {}
}
```
