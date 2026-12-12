```kotlin
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.branches
import io.cratis.chronicle.branches.RehearsalName

class RehearsalsSampleRegistration(private val eventStore: IEventStore) {
    suspend fun register() = eventStore.branches.registerRehearsal(RehearsalName("Staging"), allowMerge = false)
}
```
