```kotlin
import io.cratis.chronicle.eventSequences.AppendOptions
import io.cratis.chronicle.eventSequences.AppendResult
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScopeBuilder
import io.cratis.chronicle.events.EventType

@EventType
data class AccountRenamed(val newName: String)

suspend fun renameAccount(
    eventLog: IEventLog,
    accountId: String,
    newName: String,
    expected: EventSequenceNumber
): AppendResult {
    // The caller passes the source revision it used to decide on the rename, not a fresh tail.
    require(!expected.isUnavailable) { "Account does not exist" }
    val scope = ConcurrencyScopeBuilder()
        .withSequenceNumber(expected)
        .withEventSourceId()
        .build()
    return eventLog.append(accountId, AccountRenamed(newName), AppendOptions(concurrencyScope = scope))
}
```
