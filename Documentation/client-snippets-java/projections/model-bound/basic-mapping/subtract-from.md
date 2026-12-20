```java title="Subtract from an event"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.AddFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SubtractFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(double initialBalance) {}

@EventType
record DepositMade(double amount) {}

@EventType
record WithdrawalMade(double amount) {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
@FromEvent(eventType = DepositMade.class)
@FromEvent(eventType = WithdrawalMade.class)
class BalanceAccount {
    @SetFrom(propertyPath = "initialBalance", eventType = AccountOpened.class)
    @AddFrom(eventType = DepositMade.class, eventPropertyName = "amount")
    @SubtractFrom(eventType = WithdrawalMade.class, eventPropertyName = "amount")
    public double balance = 0.0;
}
```
