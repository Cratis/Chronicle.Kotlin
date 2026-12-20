```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Increment;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
class UserLoggedIn {}

@ReadModel
@FromEvent(eventType = UserLoggedIn.class)
class MbCountersUserStatistics {
    @Increment(eventType = UserLoggedIn.class)
    public int loginCount = 0;
}
```
