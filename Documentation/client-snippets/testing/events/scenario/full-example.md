```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.testing.EventScenario
import io.cratis.chronicle.testing.shouldHaveAppended
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@EventType
data class AuthorRegistered(val name: String)

@EventType
data class BookAdded(val title: String)

class WhenAddingABookToAnAuthorTests {

    @Test
    fun `the book is appended after the author is registered`() = runBlocking {
        val scenario = EventScenario()
        val authorId = "author-1"

        scenario.given(authorId, AuthorRegistered("Jane Smith"))

        val result = scenario.eventLog.append(authorId, BookAdded("Clean Code"))

        assertTrue(result.isSuccess)
        scenario.shouldHaveAppended<BookAdded>(authorId) { it.title == "Clean Code" }
    }
}
```
