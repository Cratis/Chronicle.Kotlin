```kotlin
import io.cratis.chronicle.IEventStore

class DecPassiveUserService(private val eventStore: IEventStore) {
    suspend fun getUserSummary(userId: String): DecPassiveUserSummary? =
        eventStore.readModels.getInstanceByKey(DecPassiveUserSummary::class, userId)
}
```
