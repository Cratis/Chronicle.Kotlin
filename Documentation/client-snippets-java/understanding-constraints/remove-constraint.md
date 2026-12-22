```java
import io.cratis.chronicle.constraints.RemoveConstraint;
import io.cratis.chronicle.events.EventType;
import io.cratis.fundamentals.concepts.ConceptAs;

@EventType
@RemoveConstraint("UniqueEmail")
public record UserRemoved(UserRemoved.UcUserId userId) {
    public record UcUserId(String value) implements ConceptAs<String> {}
}
```
