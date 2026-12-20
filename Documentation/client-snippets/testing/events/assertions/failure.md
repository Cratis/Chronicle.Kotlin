```kotlin
import io.cratis.chronicle.eventSequences.IEventLog
import org.junit.jupiter.api.Assertions.assertFalse

// Use a kernel-backed log with a rule that rejects this append.
suspend fun assertAppendRejected(eventLog: IEventLog, eventSourceId: String, event: Any) {
    val result = eventLog.append(eventSourceId, event)

    assertFalse(result.isSuccess)
}
```
