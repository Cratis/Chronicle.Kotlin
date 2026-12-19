```java
import io.cratis.chronicle.eventSequences.AppendResult;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestingAssertionsErrors {
    static void assertHasErrors(AppendResult result) {
        assertFalse(result.getErrors().isEmpty());
    }

    static void assertNoErrors(AppendResult result) {
        assertTrue(result.getErrors().isEmpty());
    }
}
```
