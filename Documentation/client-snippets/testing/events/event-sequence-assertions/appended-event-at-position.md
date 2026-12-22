```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.json.chronicleGson
import io.cratis.chronicle.testing.EventScenario
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@EventType
data class AuthorRegistered(val name: String)

@EventType
data class BookAdded(val title: String)

class AppendedEventAtPositionTests {

    @Test
    fun `an event exists at a specific position in the sequence`() = runBlocking {
        val scenario = EventScenario()
        val authorId = "author-1"

        scenario.eventLog.append(authorId, AuthorRegistered("Jane Smith"))
        scenario.eventLog.append(authorId, BookAdded("Clean Code"))

        val events = scenario.eventLog.events
        val author = chronicleGson.fromJson(events[0].content, AuthorRegistered::class.java)
        val book = chronicleGson.fromJson(events[1].content, BookAdded::class.java)

        assertEquals("Jane Smith", author.name)
        assertEquals("Clean Code", book.title)
    }
}
```
