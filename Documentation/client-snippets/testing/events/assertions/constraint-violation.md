```kotlin
import io.cratis.chronicle.eventSequences.AppendResult
import org.junit.jupiter.api.Assertions.assertTrue

object TestingAssertionsConstraintViolation {
    fun assertViolation(result: AppendResult) {
        assertTrue(result.constraintViolations.isNotEmpty())
        assertTrue(result.constraintViolations.any { it.constraintId == "TestingAssertionsUniqueAuthorName" })
    }
}
```
