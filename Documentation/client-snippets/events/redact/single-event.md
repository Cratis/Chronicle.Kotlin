```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventSequenceNumber
import io.cratis.chronicle.eventSequences.RedactionReason

/**
 * Permanently rewrites the content of a single event. This is destructive, so only redact after a
 * confirmed compliance request. A normal return means Chronicle accepted the request; it erases
 * the content afterwards, in the background.
 */
suspend fun redactAddressEvent(store: IEventStore, sequenceNumber: Long) {
    store.eventLog.redact(EventSequenceNumber(sequenceNumber), RedactionReason("GDPR erasure request"))
}
```
