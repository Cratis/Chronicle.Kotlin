```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.SetFrom
import io.cratis.chronicle.projections.SetValue
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class ProjectNoted(val note: String)

@EventType
data class ProjectNoteCleared(val placeholder: Boolean = true)

@ReadModel
@FromEvent(ProjectNoted::class)
data class MbClearingProjectNotes(
    @SetFrom("note", ProjectNoted::class)
    @SetValue(ProjectNoteCleared::class, clear = true)
    val note: String? = null
)
```
