```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetValue;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record SubscriptionStarted() {}

@EventType
record SubscriptionPaused() {}

@EventType
record SubscriptionCanceled() {}

@ReadModel
@FromEvent(eventType = SubscriptionStarted.class)
@FromEvent(eventType = SubscriptionPaused.class)
@FromEvent(eventType = SubscriptionCanceled.class)
class MbSetValueSubscription {
    @SetValue(eventType = SubscriptionStarted.class, value = "active")
    @SetValue(eventType = SubscriptionPaused.class, value = "paused")
    @SetValue(eventType = SubscriptionCanceled.class, value = "canceled")
    public String state = "";
}
```
