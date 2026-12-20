```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class EmailConfirmed(val email: String)

@Reactor
class ReactorsIndexEmailNotificationsReactor {
    fun confirmed(event: EmailConfirmed, context: EventContext) {
        sendConfirmation(event.email, context.occurred)
    }

    private fun sendConfirmation(email: String, occurred: java.time.Instant) {}
}
```
