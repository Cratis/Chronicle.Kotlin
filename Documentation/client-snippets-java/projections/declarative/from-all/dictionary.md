```java title="Declarative FromAll with a dynamic dictionary key"
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

import java.util.HashMap;
import java.util.Map;

@EventType
record UserRegistered(String name) {}

@EventType
record OrderPlaced(String orderId) {}

class EventTypeCountsReadModel {
    public String id = "";
    public Map<String, Long> eventCountByType = new HashMap<>();
}

class EventTypeCountsProjection implements IProjectionFor<EventTypeCountsReadModel> {
    @Override
    public void define(IProjectionBuilderFor<EventTypeCountsReadModel> builder) {
        builder
            .fromAll(feb -> {
                feb.count("eventCountByType", "eventType.id");
            });
    }
}
```
