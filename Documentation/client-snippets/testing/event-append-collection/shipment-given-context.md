```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.observation.ObserverRunningState
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

suspend fun verifyShipmentAppend(store: IEventStore) {
    store.eventTypes.register(OrderPlaced::class, ShipmentScheduled::class)
    val job = store.reactors.register(AppendCollectionShipmentReactor(store.eventLog))
    try {
        withTimeout(5_000) {
            while (store.observers.getAll().none {
                it.id == "AppendCollectionShipmentReactor" && it.runningState == ObserverRunningState.Active
            }) delay(50)
        }
        assertShipmentAppend(store.eventLog)
    } finally {
        job.cancel()
    }
}
```
