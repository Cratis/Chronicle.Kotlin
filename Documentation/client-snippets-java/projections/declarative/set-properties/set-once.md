```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.CausedByProperty;
import io.cratis.chronicle.projections.IProjectionBuilderFor;
import io.cratis.chronicle.projections.IProjectionFor;

@EventType
record DecSetOnceDocumentRevised(String title) {}

class DecSetOnceDocument {
    public String originalTitle = "";
    public String title = "";
    public String createdBy = "";
    public String created = "";
    public String lastRevised = "";
}

class DecSetOnceDocumentProjection implements IProjectionFor<DecSetOnceDocument> {
    @Override
    public void define(IProjectionBuilderFor<DecSetOnceDocument> builder) {
        builder.from(DecSetOnceDocumentRevised.class, fb -> {
            fb.<String>setOnce("originalTitle").toProperty("title");
            fb.<String>set("title").toProperty("title");
            fb.<String>setOnce("createdBy").toCausedBy(CausedByProperty.SUBJECT);
            fb.<String>setOnce("created").toEventContextProperty("occurred");
            fb.<String>set("lastRevised").toEventContextProperty("occurred");
        });
    }
}
```
