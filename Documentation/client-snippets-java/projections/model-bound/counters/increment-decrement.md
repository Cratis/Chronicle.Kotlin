```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Decrement;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Increment;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
class UserConnected {}

@EventType
class UserDisconnected {}

@ReadModel
@FromEvent(eventType = UserConnected.class)
@FromEvent(eventType = UserDisconnected.class)
class MbCountersServerStatistics {
    @Increment(eventType = UserConnected.class)
    @Decrement(eventType = UserDisconnected.class)
    public int activeConnections = 0;
}
```
