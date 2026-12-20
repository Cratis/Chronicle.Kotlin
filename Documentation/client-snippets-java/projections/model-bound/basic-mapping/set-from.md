```java title="Model-bound set mapping"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record UserRegistered(String name, String email) {}

@ReadModel
@FromEvent(eventType = UserRegistered.class)
class UserContact {
    @SetFrom(propertyPath = "email", eventType = UserRegistered.class)
    public String email = "";

    @SetFrom(propertyPath = "name", eventType = UserRegistered.class)
    public String name = "";
}
```
