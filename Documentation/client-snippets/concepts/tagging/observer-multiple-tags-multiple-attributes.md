```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor
import io.cratis.chronicle.observation.Tag

@Tag("Integration")
@Tag("ExternalAPI")
@Tag("Inventory")
@Reactor
class TaggingInventorySyncReactor {
    fun on(event: InventoryAdjusted) { }
}

@EventType
data class InventoryAdjusted(val id: String = "")
```
