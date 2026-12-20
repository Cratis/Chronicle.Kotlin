```java
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@ReadModel
@FromEvent(eventType = AccountOpened.class)
class IndexAutoMapMbAccountInfo {
    public String name = "";    // Automatically mapped from AccountOpened.name
    public double balance = 0;  // Automatically mapped from AccountOpened.balance
}
```
