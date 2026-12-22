```kotlin title="The event - an immutable fact"
import io.cratis.chronicle.events.EventType

@EventType
data class MessageRecorded(val message: String)
```
