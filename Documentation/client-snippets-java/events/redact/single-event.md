```java
import io.cratis.chronicle.EventStore;

import io.cratis.chronicle.java.EventLogJavaBridge;

class EventsRedactSingleEvent {
    // Permanently rewrites the content of a single event. This is destructive, so only redact after a
    // confirmed compliance request. A normal return means Chronicle accepted the request; it erases
    // the content afterwards, in the background.
    void redactAddressEvent(EventStore store, long sequenceNumber) {
        EventLogJavaBridge.redact(store.getEventLog(), sequenceNumber, "GDPR erasure request");
    }
}
```
