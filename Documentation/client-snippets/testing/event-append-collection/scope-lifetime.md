```kotlin
import io.cratis.chronicle.eventSequences.AppendedEventWithResult
import io.cratis.chronicle.testing.EventScenario
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

suspend fun collectAppends(record: (List<AppendedEventWithResult>) -> Unit) = coroutineScope {
    val eventLog = EventScenario().eventLog
    val received = CompletableDeferred<Unit>()
    // The flow is hot: start collecting before using this instance to append.
    val collector = launch(start = CoroutineStart.UNDISPATCHED) {
        eventLog.appendOperations.collect {
            record(it)
            received.complete(Unit)
        }
    }
    try {
        eventLog.append("item-1", AppendCollectionItemRegistered("Widget"))
        withTimeout(5_000) { received.await() }
    } finally {
        collector.cancelAndJoin()
    }
}
```
