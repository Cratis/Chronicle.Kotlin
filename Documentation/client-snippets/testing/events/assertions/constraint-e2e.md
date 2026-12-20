```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.constraints.Constraint
import io.cratis.chronicle.constraints.IConstraint
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.events.EventType
import io.cratis.fundamentals.concepts.ConceptAs
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

data class TestingAssertionsEmail(val value: String) : ConceptAs<String> {
    override fun value(): String = value
}

@EventType
data class TestingAssertionsAuthorRegisteredWithEmail(val email: TestingAssertionsEmail)

@Constraint(id = "TestingAssertionsUniqueAuthorEmail")
class TestingAssertionsUniqueAuthorEmail : IConstraint {
    override fun define(builder: IConstraintBuilder) {
        builder.unique {
            it.on(TestingAssertionsAuthorRegisteredWithEmail::class, TestingAssertionsAuthorRegisteredWithEmail::email)
        }
    }
}

// Use an isolated kernel-backed test store; the in-memory append helper does not enforce constraints.
suspend fun assertDuplicateAuthorEmailRejected(store: IEventStore) {
    store.eventTypes.register(TestingAssertionsAuthorRegisteredWithEmail::class)
    store.constraints.register(TestingAssertionsUniqueAuthorEmail())
    val email = TestingAssertionsEmail("author@example.com")
    val seed = store.eventLog.append("author-1", TestingAssertionsAuthorRegisteredWithEmail(email))
    assertTrue(seed.isSuccess)

    val result = store.eventLog.append("author-2", TestingAssertionsAuthorRegisteredWithEmail(email))

    assertFalse(result.isSuccess)
    assertTrue(result.constraintViolations.any { it.constraintId == "TestingAssertionsUniqueAuthorEmail" })
}
```
