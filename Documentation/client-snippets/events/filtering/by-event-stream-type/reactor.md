```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.observation.EventStreamType
import io.cratis.chronicle.observation.Reactor

@EventType
data class PaymentCaptured(val amount: Double = 0.0)

suspend fun capture(store: IEventStore, eventSourceId: String, amount: Double) =
    store.eventLog.append(eventSourceId, PaymentCaptured(amount), AppendOptions(eventStreamType = "payments"))

@EventStreamType("payments")
@Reactor
class FilterByStreamTypePaymentNotificationsReactor {
    fun paymentCaptured(event: PaymentCaptured, context: EventContext) {
        // Only handles events appended to the "payments" stream type
    }
}
```
