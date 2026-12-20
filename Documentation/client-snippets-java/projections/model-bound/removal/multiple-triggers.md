```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.RemovedWith;
import io.cratis.chronicle.projections.RemovedWithJoin;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(String name) {}

@EventType
class AccountClosed {}

@EventType
record AccountMerged(String sourceAccountId) {}

@EventType
class OrganizationClosed {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
@RemovedWith(eventType = AccountClosed.class)
@RemovedWith(eventType = AccountMerged.class, key = "sourceAccountId")
@RemovedWithJoin(eventType = OrganizationClosed.class)
class MbRemovalMultipleAccount {
    @SetFrom(propertyPath = "name", eventType = AccountOpened.class)
    public String name = "";
}
```
