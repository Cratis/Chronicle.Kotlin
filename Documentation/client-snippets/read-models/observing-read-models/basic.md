```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.readModels.ReadModel
import kotlinx.coroutines.flow.collect

@ReadModel
data class ObservingBasicOrder(val status: String = "")

// The caller cancels the collecting coroutine when the list is no longer needed.
suspend fun subscribeToOrders(store: IEventStore) {
    store.readModels.watch(ObservingBasicOrder::class).collect { changeset ->
        println("Changed: ${changeset.modelKey}")
    }
}
```
