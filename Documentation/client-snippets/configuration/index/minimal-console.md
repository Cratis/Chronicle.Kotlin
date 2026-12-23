```kotlin
import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.ChronicleOptions

fun connectMinimalConsole() {
    val client = ChronicleClient(ChronicleOptions.development())
    val eventStore = client.getEventStore("my-store")
    println("Connected to event store: ${eventStore.name}")
}
```
