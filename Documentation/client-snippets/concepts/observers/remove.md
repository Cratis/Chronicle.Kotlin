```kotlin
import io.cratis.chronicle.IEventStore

suspend fun removeObserver(store: IEventStore) {
    val result = store.observers.remove("the-observer")
    if (!result.isRemoved) {
        println("Not removed: ${result.outcome} in namespace ${result.blockingNamespace}")
    }
}
```
