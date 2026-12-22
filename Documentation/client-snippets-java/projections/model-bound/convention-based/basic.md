```java title="Convention-based mapping"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record UserRegistered(String name, String email, String registeredAt) {}

@ReadModel
@FromEvent(eventType = UserRegistered.class)
class ConventionUser {
    public String name = "";
    public String email = "";
    public String registeredAt = "";
}
```
