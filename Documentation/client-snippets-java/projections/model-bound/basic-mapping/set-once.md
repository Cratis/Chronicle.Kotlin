```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetFromContext;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record MbSetOnceDocumentRevised(String title) {}

@ReadModel
@FromEvent(eventType = MbSetOnceDocumentRevised.class)
class MbSetOnceDocument {
    @SetFrom(propertyPath = "title", eventType = MbSetOnceDocumentRevised.class, setOnce = true)
    public String originalTitle = "";

    @SetFrom(propertyPath = "title", eventType = MbSetOnceDocumentRevised.class)
    public String title = "";

    @SetFromContext(eventType = MbSetOnceDocumentRevised.class, contextProperty = "occurred", setOnce = true)
    public String created = "";
}
```
