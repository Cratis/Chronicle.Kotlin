```java
import io.cratis.chronicle.eventSequences.AppendResult;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestingAssertionsConstraintViolation {
    static void assertUniqueAuthorNameViolation(AppendResult result) {
        assertFalse(result.getConstraintViolations().isEmpty());
        assertTrue(result.getConstraintViolations().stream()
            .anyMatch(violation -> "TestingAssertionsUniqueAuthorName".equals(violation.getConstraintId())));
    }
}
```
