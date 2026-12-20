```java title="Combine specific mappings with every-event metadata"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.FromEvery;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record UserRegistered(String name, String email) {}

@EventType
record UserNameChanged(String newName) {}

@EventType
record UserEmailChanged(String newEmail) {}

@ReadModel
@FromEvent(eventType = UserRegistered.class)
@FromEvent(eventType = UserNameChanged.class)
@FromEvent(eventType = UserEmailChanged.class)
class UserProfileFromEvery {
    @SetFrom(propertyPath = "name", eventType = UserRegistered.class)
    @SetFrom(propertyPath = "newName", eventType = UserNameChanged.class)
    public String name = "";

    @SetFrom(propertyPath = "email", eventType = UserRegistered.class)
    @SetFrom(propertyPath = "newEmail", eventType = UserEmailChanged.class)
    public String email = "";

    @FromEvery(contextProperty = "occurred")
    public String lastUpdated = "";
}
```
