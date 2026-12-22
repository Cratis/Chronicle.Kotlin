```java title="Partial event shapes"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record UserRegistered(String email) {}

@EventType
record UserCompleted(String firstName, String lastName, String phone) {}

@ReadModel
@FromEvent(eventType = UserRegistered.class)
@FromEvent(eventType = UserCompleted.class)
class ConventionPartialUser {
    public String email = "";
    public String firstName = "";
    public String lastName = "";
    public String phone = "";
}
```
