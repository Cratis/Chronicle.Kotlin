```java title="Multiple set mappings"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(String accountName) {}

@EventType
record AccountRenamed(String newName) {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
@FromEvent(eventType = AccountRenamed.class)
class RenameableAccount {
    @SetFrom(propertyPath = "accountName", eventType = AccountOpened.class)
    @SetFrom(propertyPath = "newName", eventType = AccountRenamed.class)
    public String name = "";
}
```
