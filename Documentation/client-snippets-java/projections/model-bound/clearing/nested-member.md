```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.ClearWith;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.Nested;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetValue;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record ContractSigned(String title, String noticeGiven) {}

@EventType
record NoticeWithdrawn() {}

@EventType
record ContractEnded() {}

@EventType
record EmployeeHired() {}

@FromEvent(eventType = ContractSigned.class)
@ClearWith(eventType = ContractEnded.class)
class MbClearingContract {
    @SetFrom(propertyPath = "title", eventType = ContractSigned.class)
    public String title = "";

    // Clears this field of the nested object; the object itself stays.
    @SetFrom(propertyPath = "noticeGiven", eventType = ContractSigned.class)
    @SetValue(eventType = NoticeWithdrawn.class, clear = true)
    public String noticeGiven;
}

// The Kotlin client only recognizes a model-bound read model once it carries at least one root
// @FromEvent - MbClearingContract's own @FromEvent above still drives the nested object.
@ReadModel
@FromEvent(eventType = EmployeeHired.class)
class MbClearingEmployee {
    @Nested
    public MbClearingContract contract;
}
```
