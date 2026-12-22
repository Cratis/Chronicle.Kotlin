```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record AccountOpened(String name, double initialBalance) {}

@ReadModel
@FromEvent(eventType = AccountOpened.class)
class IndexAccountInfo {
    public String name = "";

    @SetFrom(propertyPath = "initialBalance")
    public double balance = 0;
}
```
