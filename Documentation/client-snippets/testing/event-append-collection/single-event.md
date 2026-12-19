```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.testing.EventScenario
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@EventType
data class AppendCollectionItemRegistered(val name: String)

class WhenCollectingASingleAppend {
    @Test
    fun `collects the event and its result`() = runBlocking {
        val eventLog = EventScenario().eventLog
        val event = AppendCollectionItemRegistered("Widget")
        withTimeout(5_000) {
            val nextAppend = async(start = CoroutineStart.UNDISPATCHED) { eventLog.appendOperations.first() }
            eventLog.append("item-1", event)

            val recorded = nextAppend.await().single()
            assertEquals(event, recorded.event)
            assertTrue(recorded.result.isSuccess)
            assertTrue(recorded.result.sequenceNumber.isActualValue)
        }
    }
}
```
