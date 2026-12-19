```kotlin
import io.cratis.chronicle.concepts.EventSourceId
import io.cratis.chronicle.constraints.Unique
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.testing.EventScenario
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertTrue

data class TestSliceBookId(val value: String) : EventSourceId {
    override fun value() = value

    companion object {
        fun newId() = TestSliceBookId(UUID.randomUUID().toString())
    }
}

@EventType
data class TestSliceBookAdded(val title: String, @property:Unique(id = "TestSliceUniqueIsbn") val isbn: String)

@EventType
data class TestSliceBookBorrowed(val borrowedBy: String)

class WhenAddingABook {
    @Test
    fun `the append succeeds`() = runBlocking {
        val scenario = EventScenario()
        val result = scenario.eventLog.append(
            TestSliceBookId.newId().value(),
            TestSliceBookAdded("The Pragmatic Programmer", "978-0135957059")
        )

        assertTrue(result.isSuccess)
    }
}
```
