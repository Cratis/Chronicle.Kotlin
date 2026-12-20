```kotlin title="Multiple nested objects on one parent"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.ClearWith
import io.cratis.chronicle.projections.FromEvent
import io.cratis.chronicle.projections.Nested
import io.cratis.chronicle.readModels.ReadModel

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@EventType
data class ValidationConfigured(val rules: String, val isStrict: Boolean)

@EventType
data class ValidationRemoved(val placeholder: Boolean = true)

@ReadModel
@FromEvent(SliceCreated::class)
data class SliceWithMultipleNestedObjects(
    val name: String = "",

    @Nested
    val command: CommandItemNestedMultiple? = null,

    @Nested
    val validation: ValidationConfigNestedMultiple? = null
)

@FromEvent(CommandSet::class)
@ClearWith(CommandCleared::class)
data class CommandItemNestedMultiple(val name: String = "", val schema: String = "")

@FromEvent(ValidationConfigured::class)
@ClearWith(ValidationRemoved::class)
data class ValidationConfigNestedMultiple(val rules: String = "", val isStrict: Boolean = false)
```
