```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetValue
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class InvoiceIssued(val amount: Double)

@EventType
data class InvoicePaid(val placeholder: Boolean = true)

@ReadModel
@FromEvent(InvoiceIssued::class)
@FromEvent(InvoicePaid::class)
data class MbSetValueInvoice(
    @SetFrom("amount", InvoiceIssued::class)
    val amount: Double = 0.0,

    @SetValue(InvoiceIssued::class, value = "issued")
    @SetValue(InvoicePaid::class, value = "paid")
    val status: String = ""
)
```
