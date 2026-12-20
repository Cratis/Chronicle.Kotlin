```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.observation.Reactor;
import io.cratis.chronicle.observation.Tag;

@Tag("Notifications")
@Tag("ExternalAPI")
@Tag("MessageQueue")
@Tag("FileSystem")
@Reactor
class TaggingByIntegrationTypeExample {
    void on(RecordSynced event) { }
}

@EventType
record RecordSynced(String id) {}
```
