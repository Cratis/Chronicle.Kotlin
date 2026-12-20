```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
class UserRegistered {}

@EventType
class OrderPlaced {}

@ReadModel
@FromEvent(eventType = UserRegistered.class)
@FromEvent(eventType = OrderPlaced.class)
class MbConstantKeyUserDashboard {
    public String name = "";

    // A per-instance property alongside a constant-keyed one on the same read model
    @Count(eventType = OrderPlaced.class, constantKey = "global-stats")
    public int platformTotalOrders = 0;
}
```
