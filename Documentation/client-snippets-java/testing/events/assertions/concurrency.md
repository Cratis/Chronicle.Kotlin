```java
import io.cratis.chronicle.eventSequences.AppendResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TestingAssertionsConcurrency {
    static void assertHasViolation(AppendResult result) {
        assertNotNull(result.getConcurrencyViolation());
    }

    static void assertNoViolation(AppendResult result) {
        assertNull(result.getConcurrencyViolation());
    }
}
```
