```java
import io.cratis.chronicle.constraints.Constraint;
import io.cratis.chronicle.constraints.IConstraint;
import io.cratis.chronicle.constraints.IConstraintBuilder;
import io.cratis.chronicle.constraints.RemoveConstraint;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.UniqueConstraintBuilderJavaBridge;

@EventType
record UcDedicatedUserRegistered(String email, String displayName) {}

@EventType
record UcDedicatedUserEmailChanged(String newEmail) {}

// Releasing the email on removal is model-bound on the JVM: the fluent unique builder has no removedWith().
@EventType
@RemoveConstraint("UniqueEmail")
record UcDedicatedUserRemoved() {}

@Constraint(id = "UniqueEmail")
class UcDedicatedUniqueEmail implements IConstraint {
    @Override
    public void define(IConstraintBuilder builder) {
        builder.unique(unique -> {
            UniqueConstraintBuilderJavaBridge.on(unique, UcDedicatedUserRegistered.class, "email");
            UniqueConstraintBuilderJavaBridge.on(unique, UcDedicatedUserEmailChanged.class, "newEmail");
            unique.ignoreCasing().withMessage("That email address is already in use.");
        });
    }
}
```
