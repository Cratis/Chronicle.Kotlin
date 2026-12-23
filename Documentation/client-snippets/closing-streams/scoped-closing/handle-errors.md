```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.CompleteStreamResult

suspend fun closeStream(store: IEventStore, eventStreamType: String, eventStreamId: String): String =
    when (val result = store.eventLog.completeStream(eventStreamType, eventStreamId)) {
        is CompleteStreamResult.Success -> "Closed at ${result.sequenceNumber.value}"
        CompleteStreamResult.AlreadyCompleted -> "Already closed by an earlier manual close"
        CompleteStreamResult.DefaultStreamCannotBeCompleted -> "The default stream cannot be closed on its own"
    }
```
