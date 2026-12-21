```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.readModels.ReadModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter

@ReadModel
data class ObservingFilteringOrder(val status: String = "")

// Filtering happens client-side, on each changeset.
suspend fun subscribeToConfirmedOrders(store: IEventStore) {
    store.readModels.watch(ObservingFilteringOrder::class)
        .filter { !it.removed && it.readModel?.status == "confirmed" }
        .collect { changeset -> println("Confirmed: ${changeset.modelKey}") }
}
```
