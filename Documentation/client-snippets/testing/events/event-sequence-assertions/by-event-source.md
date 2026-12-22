```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.testing.EventScenario
import io.cratis.chronicle.testing.shouldHaveAppended
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@EventType
data class AuthorRegistered(val name: String)

class ByEventSourceTests {

    @Test
    fun `an appended event is scoped to its own event source`() = runBlocking {
        val scenario = EventScenario()
        val author1 = "author-1"
        val author2 = "author-2"

        scenario.eventLog.append(author1, AuthorRegistered("Jane Smith"))
        scenario.eventLog.append(author2, AuthorRegistered("John Doe"))

        val first = scenario.shouldHaveAppended<AuthorRegistered>(author1) { it.name == "Jane Smith" }
        val second = scenario.shouldHaveAppended<AuthorRegistered>(author2) { it.name == "John Doe" }

        assertEquals("Jane Smith", first.name)
        assertEquals("John Doe", second.name)
    }
}
```
