```kotlin
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.events.EventType

@EventType
data class PayrollRunCompleted(val employeeId: String, val amount: Double)

suspend fun subscribeToPayroll(store: EventStore) {
    store.eventStoreSubscriptions.subscribe("payroll-inbox", "PayrollEventStore") { builder ->
        builder.withEventType(PayrollRunCompleted::class)
    }
}
```
