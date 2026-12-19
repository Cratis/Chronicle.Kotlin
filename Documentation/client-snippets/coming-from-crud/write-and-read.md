```kotlin
import io.cratis.chronicle.IEventStore

class CrudComparisonCustomerAddressUpdater(private val eventStore: IEventStore) {
    suspend fun changeAddress(customerId: String, newAddress: String): CrudComparisonCustomerCard? {
        val result = eventStore.eventLog.append(customerId, CrudComparisonAddressChanged(newAddress))
        check(result.isSuccess) { "The address change was not appended." }

        return eventStore.readModels.getInstanceByKey(CrudComparisonCustomerCard::class, customerId)
    }
}
```
