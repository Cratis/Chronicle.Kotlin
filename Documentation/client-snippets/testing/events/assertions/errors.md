```kotlin
import io.cratis.chronicle.eventSequences.AppendResult
import org.junit.jupiter.api.Assertions.assertTrue

object TestingAssertionsErrors {
    fun assertHasErrors(result: AppendResult) = assertTrue(result.errors.isNotEmpty())

    fun assertNoErrors(result: AppendResult) = assertTrue(result.errors.isEmpty())
}
```
