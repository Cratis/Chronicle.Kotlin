```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(String name, double initialBalance) {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
class IndexExplicitMbAccountInfo {
    @SetFrom(propertyPath = "name", eventType = AccountOpened.class)
    public String name = "";

    @SetFrom(propertyPath = "initialBalance", eventType = AccountOpened.class)
    public double balance = 0;
}
```
