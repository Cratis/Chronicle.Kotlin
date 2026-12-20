```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.testing.EventScenario
import io.cratis.chronicle.testing.shouldHaveAppended
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

@EventType
data class AuthorRegistered(val name: String)

class PredicateTests {

    @Test
    fun `an appended event satisfies a condition`() = runBlocking {
        val scenario = EventScenario()

        scenario.eventLog.append("author-1", AuthorRegistered("Jane Smith"))

        scenario.shouldHaveAppended<AuthorRegistered> { it.name == "Jane Smith" }
    }
}
```
