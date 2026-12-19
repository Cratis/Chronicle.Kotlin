```java
import io.cratis.chronicle.IEventStore;
import io.cratis.chronicle.java.EventSeedingBuilderJavaBridge;
import io.cratis.chronicle.java.EventSeedingServiceJavaBridge;
import io.cratis.chronicle.seeding.ICanSeedEvents;

import java.util.List;

class EvtSeedingCorrection {
    static void register(IEventStore eventStore, String userId, String email, String displayName) {
        // Each call builds a fresh seed request from just the seeders passed in.
        ICanSeedEvents correctedSeeder = builder -> EventSeedingBuilderJavaBridge.forEventType(
            builder,
            EvtSeedingUserRegistered.class,
            userId,
            List.of(new EvtSeedingUserRegistered(email, displayName)));

        EventSeedingServiceJavaBridge.seed(eventStore.getSeeding(), correctedSeeder);
    }
}
```
