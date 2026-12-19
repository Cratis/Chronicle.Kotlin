```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.testing.EventScenario
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@EventType
data class AppendCollectionItemRenamed(val name: String)

class WhenCollectingABatchAppend {
    @Test
    fun `collects both events in append order`() = runBlocking {
        val eventLog = EventScenario().eventLog
        val registered = AppendCollectionItemRegistered("Widget")
        val renamed = AppendCollectionItemRenamed("New name")
        withTimeout(5_000) {
            val nextAppend = async(start = CoroutineStart.UNDISPATCHED) { eventLog.appendOperations.first() }
            eventLog.appendMany("item-1", listOf(registered, renamed))

            val events = nextAppend.await()
            assertEquals(listOf(registered, renamed), events.map { it.event })
        }
    }
}
```
