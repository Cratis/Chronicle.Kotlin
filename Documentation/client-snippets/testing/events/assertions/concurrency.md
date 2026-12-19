```kotlin
import io.cratis.chronicle.eventSequences.AppendResult
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull

object TestingAssertionsConcurrency {
    fun assertHasViolations(result: AppendResult) = assertNotNull(result.concurrencyViolation)

    fun assertNoViolations(result: AppendResult) = assertNull(result.concurrencyViolation)
}
```
