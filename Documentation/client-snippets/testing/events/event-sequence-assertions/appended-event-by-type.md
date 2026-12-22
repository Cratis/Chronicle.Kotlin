```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.testing.EventScenario
import io.cratis.chronicle.testing.shouldHaveAppended
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

@EventType
data class AuthorRegistered(val name: String)

@EventType
data class BookAdded(val title: String)

class AppendedEventByTypeTests {

    @Test
    fun `at least one event of a type was appended somewhere in the sequence`() = runBlocking {
        val scenario = EventScenario()
        val authorId = "author-1"

        scenario.eventLog.append(authorId, AuthorRegistered("Jane Smith"))
        scenario.eventLog.append(authorId, BookAdded("Clean Code"))

        scenario.shouldHaveAppended<AuthorRegistered>()
        scenario.shouldHaveAppended<BookAdded>()
    }
}
```
