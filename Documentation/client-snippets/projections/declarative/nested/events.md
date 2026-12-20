```kotlin title="Nested object events"
import io.cratis.chronicle.events.EventType

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)
```
