```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(String name) {}

@EventType
record AccountClosed(String accountId) {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
@RemovedWith(eventType = AccountClosed.class, key = "accountId")
class MbRemovalWithKeyAccount {
    @SetFrom(propertyPath = "name", eventType = AccountOpened.class)
    public String name = "";
}
```
