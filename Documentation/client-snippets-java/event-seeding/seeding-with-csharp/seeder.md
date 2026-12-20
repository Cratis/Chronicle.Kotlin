```java
import io.cratis.chronicle.seeding.ICanSeedEvents;
import io.cratis.chronicle.seeding.IEventSeedingBuilder;
import io.cratis.chronicle.seeding.Seeder;

import io.cratis.chronicle.java.EventSeedingBuilderJavaBridge;

import java.util.List;

@Seeder
class EvtSeedingUserSeeding implements ICanSeedEvents {
    @Override
    public void seed(IEventSeedingBuilder builder) {
        EventSeedingBuilderJavaBridge.forEventType(
            builder,
            UserRegistered.class,
            "user-123",
            List.of(new UserRegistered("john@example.com", "John")));

        builder.forEventSource(
            "user-456",
            List.of(
                new UserRegistered("jane@example.com", "Jane"),
                new EmailVerified("jane@example.com")));
    }
}
```
