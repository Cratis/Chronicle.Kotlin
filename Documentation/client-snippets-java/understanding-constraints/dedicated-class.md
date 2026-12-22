```java
import io.cratis.chronicle.constraints.Constraint;
import io.cratis.chronicle.constraints.IConstraint;
import io.cratis.chronicle.constraints.IConstraintBuilder;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.UniqueConstraintBuilderJavaBridge;

@EventType
record UserRegistered(String email, String displayName) {}

@EventType
record UserEmailChanged(String newEmail) {}

// This fluent constraint checks email changes and registrations; it declares no release event.

@Constraint(id = "UniqueEmail")
class UcDedicatedUniqueEmail implements IConstraint {
    @Override
    public void define(IConstraintBuilder builder) {
        builder.unique(unique -> {
            UniqueConstraintBuilderJavaBridge.on(unique, UserRegistered.class, "email");
            UniqueConstraintBuilderJavaBridge.on(unique, UserEmailChanged.class, "newEmail");
            unique.ignoreCasing().withMessage("That email address is already in use.");
        });
    }
}
```
