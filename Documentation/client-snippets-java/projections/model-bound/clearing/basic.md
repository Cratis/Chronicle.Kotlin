```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetValue;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ProjectNoted(String note) {}

@EventType
record ProjectNoteCleared() {}

@ReadModel
@FromEvent(eventType = ProjectNoted.class)
class MbClearingProjectNotes {
    @SetFrom(propertyPath = "note", eventType = ProjectNoted.class)
    @SetValue(eventType = ProjectNoteCleared.class, clear = true)
    public String note;
}
```
