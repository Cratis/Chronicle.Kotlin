```java
import io.cratis.chronicle.compliance.Pii;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetFromContext;
import io.cratis.chronicle.projections.SetValue;

@FromEvent(eventType = BookRegistered.class)
@FromEvent(eventType = BookBorrowed.class)
@FromEvent(eventType = BookReturned.class)
class ChoosingStyleBookStatusModelBound {
    @SetFromContext(eventType = BookRegistered.class, contextProperty = "eventSourceId")
    @SetFromContext(eventType = BookBorrowed.class, contextProperty = "eventSourceId")
    @SetFromContext(eventType = BookReturned.class, contextProperty = "eventSourceId")
    public String id = "";

    @SetFrom(propertyPath = "title", eventType = BookRegistered.class)
    public String title = null;

    @SetFrom(propertyPath = "isbn", eventType = BookRegistered.class)
    public String isbn = null;

    @SetValue(eventType = BookRegistered.class, value = "false")
    @SetValue(eventType = BookBorrowed.class, value = "true")
    @SetValue(eventType = BookReturned.class, value = "false")
    public boolean isBorrowed = false;

    @Pii
    @SetFrom(propertyPath = "memberName", eventType = BookBorrowed.class)
    @SetValue(eventType = BookRegistered.class, clear = true)
    @SetValue(eventType = BookReturned.class, clear = true)
    public String borrowedBy = null;
}
```
