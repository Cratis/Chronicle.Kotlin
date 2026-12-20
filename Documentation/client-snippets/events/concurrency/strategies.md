```kotlin
import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.eventSequences.AppendResult
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScopeBuilder
import io.cratis.chronicle.events.EventType

@EventType
data class ConcurrencyStrategyAccountNameChanged(val newName: String)

suspend fun updateAccountWithOptimisticScope(eventLog: IEventLog, accountId: String, newName: String): AppendResult {
    // For an existing account, read and apply the source tail explicitly.
    val expected = eventLog.getTailSequenceNumber(accountId)
    val scope = ConcurrencyScopeBuilder()
        .withSequenceNumber(expected)
        .withEventSourceId()
        .build()
    return eventLog.append(accountId, ConcurrencyStrategyAccountNameChanged(newName), AppendOptions(concurrencyScope = scope))
}
```
