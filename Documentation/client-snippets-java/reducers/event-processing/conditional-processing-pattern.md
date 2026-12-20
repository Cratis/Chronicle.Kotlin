```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reducer;
import io.cratis.chronicle.readModels.ReadModel;

import java.util.UUID;

@EventType
record AccountOpened(UUID accountId) {}

@EventType
record DepositMade(double amount) {}

@EventType
record AccountClosed() {}

@ReadModel
record EventProcessingAccount(UUID accountId, double balance, boolean isActive) {
    EventProcessingAccount() {
        this(new UUID(0, 0), 0.0, false);
    }
}

@Reducer
class EventProcessingAccountReducer {
    EventProcessingAccount opened(AccountOpened event, EventProcessingAccount current, EventContext context) {
        return new EventProcessingAccount(event.accountId(), 0.0, true);
    }

    EventProcessingAccount depositMade(DepositMade event, EventProcessingAccount current, EventContext context) {
        // Skip if account doesn't exist or is not active
        if (current == null || !current.isActive()) return current;

        return new EventProcessingAccount(current.accountId(), current.balance() + event.amount(), current.isActive());
    }

    EventProcessingAccount closed(AccountClosed event, EventProcessingAccount current, EventContext context) {
        if (current == null) return null;

        return new EventProcessingAccount(current.accountId(), current.balance(), false);
    }
}
```
