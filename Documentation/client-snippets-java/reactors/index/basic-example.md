```java
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;
import java.time.Instant;

@EventType
record EmailConfirmed(String email) {}

@Reactor
class ReactorsIndexEmailNotificationsReactor {
    void confirmed(EmailConfirmed event, EventContext context) {
        sendConfirmation(event.email(), context.getOccurred());
    }

    private void sendConfirmation(String email, Instant occurred) {}
}
```
