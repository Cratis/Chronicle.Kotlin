```kotlin
import io.cratis.chronicle.constraints.Constraint
import io.cratis.chronicle.constraints.IConstraint
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.events.EventType

@EventType
data class UserRegistered(val email: String, val displayName: String)

@EventType
data class UserEmailChanged(val newEmail: String)

// This fluent constraint checks email changes and registrations; it declares no release event.

@Constraint(id = "UniqueEmail")
class UcDedicatedUniqueEmail : IConstraint {
    override fun define(builder: IConstraintBuilder) {
        builder.unique { unique ->
            unique
                .on(UserRegistered::class, UserRegistered::email)
                .on(UserEmailChanged::class, UserEmailChanged::newEmail)
                .ignoreCasing()
                .withMessage("That email address is already in use.")
        }
    }
}
```
