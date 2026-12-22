```kotlin
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.events.EventType

@EventType
data class PayrollRunCompleted(val employeeId: String)

@EventType
data class PayrollRunFailed(val employeeId: String, val reason: String)

suspend fun subscribeToPayrollOutcomes(store: EventStore) {
    store.eventStoreSubscriptions.subscribe("payroll-outcomes", "PayrollEventStore") { builder ->
        builder
            .withEventType(PayrollRunCompleted::class)
            .withEventType(PayrollRunFailed::class)
    }
}
```
