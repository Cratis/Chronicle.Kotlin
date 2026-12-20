```java
import io.cratis.chronicle.java.BlockingEventSequence;

import static org.junit.jupiter.api.Assertions.assertFalse;

public class TestingAssertionsFailure {
    // Use a kernel-backed log with a rule that rejects this append.
    public static void assertAppendRejected(BlockingEventSequence eventLog, String sourceId, Object event) {
        var result = eventLog.append(sourceId, event);

        assertFalse(result.isSuccess());
    }
}
```
