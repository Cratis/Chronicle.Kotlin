```java title="Multiple convention events"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record UserProfileCreated(String name, String email) {}

@EventType
record UserProfileUpdated(String name, String email, String phone) {}

@ReadModel
@FromEvent(eventType = UserProfileCreated.class)
@FromEvent(eventType = UserProfileUpdated.class)
class ConventionUserProfile {
    public String name = "";
    public String email = "";
    public String phone = "";
}
```
