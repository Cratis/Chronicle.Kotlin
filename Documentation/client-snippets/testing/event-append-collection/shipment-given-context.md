```kotlin
import io.cratis.chronicle.IEventStore
import kotlinx.coroutines.Job

// The fixture waits for reactor readiness and cancels the job at teardown.
suspend fun registerAppendCollectionShipment(store: IEventStore): Job {
    store.eventTypes.register(AppendCollectionOrderPlaced::class, AppendCollectionShipmentScheduled::class)
    return store.reactors.register(AppendCollectionShipmentReactor(store.eventLog))
}
```
