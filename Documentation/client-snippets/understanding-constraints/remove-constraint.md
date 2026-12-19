```kotlin
import io.cratis.chronicle.constraints.RemoveConstraint
import io.cratis.chronicle.events.EventType
import io.cratis.fundamentals.concepts.ConceptAs
import java.util.UUID

data class UcUserId(val value: UUID) : ConceptAs<UUID> {
    override fun value(): UUID = value
}

@EventType
@RemoveConstraint("UniqueEmail")
data class UcUserRemoved(val userId: UcUserId)
```
