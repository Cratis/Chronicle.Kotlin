```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.AppendResult
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.events.EventType

@EventType
data class MoneyWithdrawn(val amount: Double)

@EventType
data class MoneyDeposited(val amount: Double)

class TaggedTransferService(private val eventStore: IEventStore) {
    suspend fun transfer(fromAccount: String, toAccount: String, amount: Double): List<AppendResult> {
        val events = listOf(
            EventForEventSourceId(fromAccount, MoneyWithdrawn(amount), tags = listOf("transfer", "audit")),
            EventForEventSourceId(toAccount, MoneyDeposited(amount), tags = listOf("transfer", "audit"))
        )

        return eventStore.eventLog.appendMany(events)
    }
}
```
