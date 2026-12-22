```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.events.EventType;

import io.cratis.chronicle.java.EventStoreSubscriptionBuilderJavaBridge;
import io.cratis.chronicle.java.EventStoreSubscriptionsServiceJavaBridge;

@EventType
record PayrollRunCompleted(String employeeId) {}

@EventType
record PayrollRunFailed(String employeeId, String reason) {}

class SubscriptionsExplicitFiltering {
    void subscribeToPayrollOutcomes(EventStore store) {
        EventStoreSubscriptionsServiceJavaBridge.subscribe(store.getEventStoreSubscriptions(), "payroll-outcomes", "PayrollEventStore", builder -> {
            EventStoreSubscriptionBuilderJavaBridge.withEventType(builder, PayrollRunCompleted.class);
            EventStoreSubscriptionBuilderJavaBridge.withEventType(builder, PayrollRunFailed.class);
        });
    }
}
```
