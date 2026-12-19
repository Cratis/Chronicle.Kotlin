```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventForEventSourceId
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScope
import io.cratis.chronicle.events.EventType
import java.math.BigDecimal

@EventType
data class TransferDebited(val amount: BigDecimal)

@EventType
data class TransferCredited(val amount: BigDecimal)

suspend fun tryCommitTransfer(store: IEventStore, expectedAuthorizationRevision: EventSequenceNumber): Boolean {
    val results = store.eventLog.appendMany(
        listOf(
            EventForEventSourceId("account-from", TransferDebited(BigDecimal("100.00"))),
            EventForEventSourceId("account-to", TransferCredited(BigDecimal("100.00")))
        ),
        concurrencyScopes = mapOf(
            "authorization-history" to ConcurrencyScope(
                expectedAuthorizationRevision,
                eventSourceId = false,
                eventStreamType = "authorization"
            )
        )
    )
    return results.all { it.isSuccess }
}
```
