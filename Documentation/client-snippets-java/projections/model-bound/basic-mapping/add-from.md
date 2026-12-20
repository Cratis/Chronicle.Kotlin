```java title="Add from an event"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.AddFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(double initialBalance) {}

@EventType
record DepositMade(double amount) {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
@FromEvent(eventType = DepositMade.class)
class DepositAccount {
    @SetFrom(propertyPath = "initialBalance", eventType = AccountOpened.class)
    @AddFrom(eventType = DepositMade.class, eventPropertyName = "amount")
    public double balance = 0.0;
}
```
