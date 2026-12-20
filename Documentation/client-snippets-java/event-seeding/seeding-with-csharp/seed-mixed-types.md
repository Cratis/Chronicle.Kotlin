```java
import io.cratis.chronicle.seeding.ICanSeedEvents;
import io.cratis.chronicle.seeding.IEventSeedingBuilder;
import io.cratis.chronicle.seeding.Seeder;

import java.util.List;

@Seeder
class EvtSeedingMixedTypesSeeding implements ICanSeedEvents {
    @Override
    public void seed(IEventSeedingBuilder builder) {
        builder.forEventSource(
            "user-123",
            List.of(
                new UserRegistered("john@example.com", "John"),
                new EmailVerified("john@example.com"),
                new ProfileUpdated("John Doe")));
    }
}
```
