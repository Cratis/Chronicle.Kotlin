```kotlin
import io.cratis.chronicle.compliance.Pii
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetFromContext
import io.cratis.chronicle.projections.SetValue

@FromEvent(BookRegistered::class)
@FromEvent(BookBorrowed::class)
@FromEvent(BookReturned::class)
data class ChoosingStyleBookStatusModelBound(
    @SetFromContext(BookRegistered::class, "eventSourceId")
    @SetFromContext(BookBorrowed::class, "eventSourceId")
    @SetFromContext(BookReturned::class, "eventSourceId")
    val id: String = "",

    @SetFrom("title", BookRegistered::class)
    val title: String? = null,

    @SetFrom("isbn", BookRegistered::class)
    val isbn: String? = null,

    @SetValue(BookRegistered::class, value = "false")
    @SetValue(BookBorrowed::class, value = "true")
    @SetValue(BookReturned::class, value = "false")
    val isBorrowed: Boolean = false,

    @property:Pii
    @SetFrom("memberName", BookBorrowed::class)
    @SetValue(BookRegistered::class, clear = true)
    @SetValue(BookReturned::class, clear = true)
    val borrowedBy: String? = null
)
```
