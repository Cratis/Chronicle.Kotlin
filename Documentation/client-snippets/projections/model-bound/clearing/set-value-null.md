```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetValue
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class InvoiceIssued(val reference: String)

@EventType
data class InvoiceVoided(val placeholder: Boolean = true)

@ReadModel
@FromEvent(InvoiceIssued::class)
data class MbClearingInvoice(
    // AutoMap sets this from the matching "reference" property on InvoiceIssued; SetValue
    // with clear = true is the only way to null it back out - @ClearWith targets CLASS only, so it
    // cannot sit on a plain scalar property the way the .NET client's [ClearWith<T>] can.
    @SetValue(InvoiceVoided::class, clear = true)
    val reference: String? = null
)
```
