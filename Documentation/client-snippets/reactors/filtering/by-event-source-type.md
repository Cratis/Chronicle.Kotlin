```kotlin
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.observation.EventSourceType
import io.cratis.chronicle.observation.Reactor

@EventType
data class CustomerRegistered(val emailAddress: String)

class ReactorsFilteringCustomerService(private val eventLog: IEventLog) {
    suspend fun register(eventSourceId: String, emailAddress: String) =
        eventLog.append(
            eventSourceId,
            CustomerRegistered(emailAddress),
            AppendOptions(eventSourceType = "customer")
        )
}

@Reactor
@EventSourceType("customer")
class ReactorsFilteringCustomerWelcomeReactor {
    fun registered(event: CustomerRegistered, context: EventContext) {
    }
}
```
