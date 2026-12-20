```kotlin
import io.cratis.chronicle.constraints.Constraint
import io.cratis.chronicle.constraints.IConstraint
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.constraints.RemoveConstraint
import io.cratis.chronicle.events.EventType

@EventType
data class UcDedicatedUserRegistered(val email: String, val displayName: String)

@EventType
data class UcDedicatedUserEmailChanged(val newEmail: String)

// Releasing the email on removal is model-bound on the JVM: the fluent unique builder has no removedWith().
@EventType
@RemoveConstraint("UniqueEmail")
class UcDedicatedUserRemoved

@Constraint(id = "UniqueEmail")
class UcDedicatedUniqueEmail : IConstraint {
    override fun define(builder: IConstraintBuilder) {
        builder.unique { unique ->
            unique
                .on(UcDedicatedUserRegistered::class, UcDedicatedUserRegistered::email)
                .on(UcDedicatedUserEmailChanged::class, UcDedicatedUserEmailChanged::newEmail)
                .ignoreCasing()
                .withMessage("That email address is already in use.")
        }
    }
}
```
