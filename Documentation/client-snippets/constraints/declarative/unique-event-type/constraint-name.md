```kotlin
// Requires io.cratis:chronicle 6.5.0 or later.
import io.cratis.chronicle.constraints.Constraint
import io.cratis.chronicle.constraints.IConstraint
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.events.EventType

@EventType
class ConstraintsUniqueEventTypeNamedProjectInitialized

@Constraint(id = "UniqueProjectInitialization")
class ConstraintsUniqueEventTypeNamedProjectInitialization : IConstraint {
    override fun define(builder: IConstraintBuilder) {
        builder.uniqueFor(
            ConstraintsUniqueEventTypeNamedProjectInitialized::class,
            message = "A project can only be initialized once."
        )
    }
}
```
