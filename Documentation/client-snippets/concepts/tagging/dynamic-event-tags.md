```kotlin
import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.events.EventType

@EventType
data class UserLoggedIn(val userId: String)

class TaggingUserLoginService(private val eventLog: IEventLog) {
    suspend fun recordLogin(eventSourceId: String) {
        eventLog.append(
            eventSourceId,
            UserLoggedIn("user123"),
            AppendOptions(tags = listOf("production", "critical"))
        )
    }
}
```
