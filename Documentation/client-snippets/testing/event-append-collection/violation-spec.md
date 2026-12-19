```kotlin
import io.cratis.chronicle.eventSequences.IEventLog
import java.util.UUID
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

// Use the registered constraint and reactor, with the same kernel-backed log as the reactor.
suspend fun assertFollowUpViolation(eventLog: IEventLog) = withTimeout(5_000) {
    val existingSource = UUID.randomUUID().toString()
    val newSource = UUID.randomUUID().toString()
    val uniqueValue = UUID.randomUUID().toString()
    val followUp = AppendCollectionUniqueValueFollowUp(uniqueValue)
    assertTrue(eventLog.append(existingSource, followUp).isSuccess)

    val attemptedFollowUp = async(start = CoroutineStart.UNDISPATCHED) {
        eventLog.appendOperations.first { batch ->
            batch.any { it.context.eventSourceId == newSource && it.event is AppendCollectionUniqueValueFollowUp }
        }.single { it.context.eventSourceId == newSource && it.event is AppendCollectionUniqueValueFollowUp }
    }
    assertTrue(eventLog.append(newSource, AppendCollectionUniqueValueRecorded(uniqueValue)).isSuccess)

    val recorded = attemptedFollowUp.await()
    assertEquals(followUp, recorded.event)
    assertFalse(recorded.result.isSuccess)
    assertTrue(recorded.result.constraintViolations.any { it.constraintId == "AppendCollectionUniqueFollowUpValue" })
}
```
