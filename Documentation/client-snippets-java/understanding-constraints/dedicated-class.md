```java
import io.cratis.chronicle.constraints.Constraint;
import io.cratis.chronicle.constraints.IConstraint;
import io.cratis.chronicle.constraints.IConstraintBuilder;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.UniqueConstraintBuilderJavaBridge;

public class DedicatedEmailConstraint {
    @EventType
    public record UserRegistered(String email, String displayName) {}

    @EventType
    public record UserEmailChanged(String newEmail) {}

    // This builder cannot release the claim when a user is removed.
    @Constraint(id = "UniqueEmail")
    public static class UniqueEmail implements IConstraint {
        @Override
        public void define(IConstraintBuilder builder) {
            builder.unique(unique -> {
                UniqueConstraintBuilderJavaBridge.on(unique, UserRegistered.class, "email");
                UniqueConstraintBuilderJavaBridge.on(unique, UserEmailChanged.class, "newEmail")
                    .ignoreCasing()
                    .withMessage("That email address is already in use.");
            });
        }
    }
}
```
