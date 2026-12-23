```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Projection;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record StableIdentityAccountOpened(String name) {}

// Before a rename, this read model was Accounts.AccountInfo.
// Keep its previous projection ID while renaming the Java type.
@Projection(id = "Accounts.AccountInfo")
@ReadModel
@FromEvent(eventType = StableIdentityAccountOpened.class)
class StableIdentityRenamedAccountInfo {
    public String name = "";
}
```
