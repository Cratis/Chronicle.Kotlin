```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.Count;
import io.cratis.chronicle.projections.Decrement;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Increment;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
class OrderPlaced {}

@EventType
class UserLoggedIn {}

@EventType
class UserLoggedOut {}

@EventType
class ErrorOccurred {}

@ReadModel
@FromEvent(eventType = OrderPlaced.class)
@FromEvent(eventType = UserLoggedIn.class)
@FromEvent(eventType = UserLoggedOut.class)
@FromEvent(eventType = ErrorOccurred.class)
class MbConstantKeySystemMetrics {
    @Count(eventType = OrderPlaced.class, constantKey = "metrics")
    public int totalOrders = 0;

    @Increment(eventType = UserLoggedIn.class, constantKey = "metrics")
    @Decrement(eventType = UserLoggedOut.class, constantKey = "metrics")
    public int activeSessions = 0;

    @Count(eventType = ErrorOccurred.class, constantKey = "metrics")
    public int totalErrors = 0;
}
```
