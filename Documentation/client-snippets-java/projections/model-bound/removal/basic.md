```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(String name, double balance) {}

@EventType
class AccountClosed {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
@RemovedWith(eventType = AccountClosed.class)
class MbRemovalAccount {
    @SetFrom(propertyPath = "name", eventType = AccountOpened.class)
    public String name = "";

    @SetFrom(propertyPath = "balance", eventType = AccountOpened.class)
    public double balance = 0.0;
}
```
