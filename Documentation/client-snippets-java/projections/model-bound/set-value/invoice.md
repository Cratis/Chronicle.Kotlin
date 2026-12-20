```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.projections.SetFrom;
import io.cratis.chronicle.projections.SetValue;
import io.cratis.chronicle.readModels.ReadModel;

@EventType
record InvoiceIssued(double amount) {}

@EventType
record InvoicePaid() {}

@ReadModel
@FromEvent(eventType = InvoiceIssued.class)
@FromEvent(eventType = InvoicePaid.class)
class MbSetValueInvoice {
    @SetFrom(propertyPath = "amount", eventType = InvoiceIssued.class)
    public double amount = 0.0;

    @SetValue(eventType = InvoiceIssued.class, value = "issued")
    @SetValue(eventType = InvoicePaid.class, value = "paid")
    public String status = "";
}
```
