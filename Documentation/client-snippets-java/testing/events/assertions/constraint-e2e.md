```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.constraints.Constraint;
import io.cratis.chronicle.constraints.IConstraint;
import io.cratis.chronicle.constraints.IConstraintBuilder;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.BlockingEventSequence;
import io.cratis.chronicle.java.ConstraintsServiceJavaBridge;
import io.cratis.chronicle.java.EventTypesServiceJavaBridge;
import io.cratis.chronicle.java.UniqueConstraintBuilderJavaBridge;
import io.cratis.fundamentals.concepts.ConceptAs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestingAssertionsConstraintEndToEnd {
    public record Email(String value) implements ConceptAs<String> {}

    @EventType
    public record AuthorRegisteredWithEmail(Email email) {}

    @Constraint(id = "TestingAssertionsUniqueAuthorEmail")
    public static class UniqueAuthorEmail implements IConstraint {
        @Override
        public void define(IConstraintBuilder builder) {
            builder.unique(unique -> {
                UniqueConstraintBuilderJavaBridge.on(unique, AuthorRegisteredWithEmail.class, "email");
            });
        }
    }

    // Use an isolated kernel-backed test store; the in-memory append helper does not enforce constraints.
    public static void assertDuplicateAuthorEmailRejected(IEventStore store) {
        EventTypesServiceJavaBridge.register(store.getEventTypes(), AuthorRegisteredWithEmail.class);
        ConstraintsServiceJavaBridge.register(store.getConstraints(), new UniqueAuthorEmail());
        var eventLog = new BlockingEventSequence(store.getEventLog());
        var email = new Email("author@example.com");
        var seed = eventLog.append("author-1", new AuthorRegisteredWithEmail(email));
        assertTrue(seed.isSuccess());

        var result = eventLog.append("author-2", new AuthorRegisteredWithEmail(email));

        assertFalse(result.isSuccess());
        assertTrue(result.getConstraintViolations().stream()
            .anyMatch(violation -> "TestingAssertionsUniqueAuthorEmail".equals(violation.getConstraintId())));
    }
}
```
