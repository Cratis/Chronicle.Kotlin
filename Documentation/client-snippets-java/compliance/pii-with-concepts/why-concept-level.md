```java
import io.cratis.chronicle.compliance.Pii;
import io.cratis.fundamentals.concepts.ConceptAs;
import io.cratis.chronicle.events.EventType;

// Property-level alternative: requires repetition across every event.
class PropertyLevel {
    @EventType
    record EmployeeRegistered(@Pii String name, String department) {}

    // must remember @Pii again
    @EventType
    record EmployeeNameChanged(@Pii String newName) {}
}

// Concept-level: declare once, apply everywhere automatically
@Pii
record PiiConceptsComparisonPersonName(String value) implements ConceptAs<String> {
}

// name is encrypted
@EventType
record EmployeeRegistered(PiiConceptsComparisonPersonName name, String department) {
}

// also encrypted, no extra annotation needed
@EventType
record EmployeeNameChanged(PiiConceptsComparisonPersonName newName) {
}
```
