```kotlin
import io.cratis.chronicle.IEventStore
import kotlinx.coroutines.Job

// The fixture waits for reactor readiness and cancels the job at teardown.
suspend fun registerAppendCollectionViolation(store: IEventStore): Job {
    store.eventTypes.register(AppendCollectionUniqueValueRecorded::class, AppendCollectionUniqueValueFollowUp::class)
    store.constraints.register(AppendCollectionUniqueValueConstraint())
    return store.reactors.register(AppendCollectionUniqueValueReactor(store.eventLog))
}
```
