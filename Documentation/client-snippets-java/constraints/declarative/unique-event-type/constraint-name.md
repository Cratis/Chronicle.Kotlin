```java
import io.cratis.chronicle.constraints.Constraint;
import io.cratis.chronicle.constraints.IConstraint;
import io.cratis.chronicle.constraints.IConstraintBuilder;
import io.cratis.chronicle.events.EventType;

@Constraint(id = "UniqueProjectInitialization")
public class ConstraintsUniqueEventTypeNamedProjectInitialization implements IConstraint {
    @EventType
    public record ProjectInitialized() {}

    @Override
    public void define(IConstraintBuilder builder) {
        builder.uniqueFor(
            ProjectInitialized.class,
            "A project can only be initialized once.");
    }
}
```
