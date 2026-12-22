```kotlin
import io.cratis.chronicle.compliance.Pii
import io.cratis.fundamentals.concepts.ConceptAs
import io.cratis.chronicle.events.EventType

// Property-level alternative: requires repetition across every event.
object PropertyLevel {
    @EventType
    data class EmployeeRegistered(@Pii val name: String, val department: String)

    @EventType
    data class EmployeeNameChanged(@Pii val newName: String) // must remember @Pii again
}

// Concept-level: declare once, apply everywhere automatically
@Pii
data class PiiConceptsComparisonPersonName(val value: String) : ConceptAs<String> {
    override fun value(): String = value
}

// name is encrypted
@EventType
data class EmployeeRegistered(val name: PiiConceptsComparisonPersonName, val department: String)

// also encrypted, no extra annotation needed
@EventType
data class EmployeeNameChanged(val newName: PiiConceptsComparisonPersonName)
```
