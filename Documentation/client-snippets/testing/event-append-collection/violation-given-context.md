```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.observation.ObserverRunningState
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

suspend fun verifyFollowUpViolation(store: IEventStore) {
    store.eventTypes.register(ValueSubmitted::class, ValueClaimed::class)
    store.constraints.register(AppendCollectionUniqueValueConstraint())
    val job = store.reactors.register(AppendCollectionUniqueValueReactor(store.eventLog))
    try {
        withTimeout(5_000) {
            while (store.observers.getAll().none {
                it.id == "AppendCollectionUniqueValueReactor" && it.runningState == ObserverRunningState.Active
            }) delay(50)
        }
        assertFollowUpViolation(store.eventLog)
    } finally {
        job.cancel()
    }
}
```
