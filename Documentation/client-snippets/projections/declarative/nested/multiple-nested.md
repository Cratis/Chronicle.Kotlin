```kotlin title="Multiple nested objects"
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.projections.IProjectionBuilderFor
import io.cratis.chronicle.projections.IProjectionFor

@EventType
data class SliceCreated(val name: String)

@EventType
data class CommandSet(val name: String, val schema: String)

@EventType
data class CommandCleared(val placeholder: Boolean = true)

@EventType
data class ValidationConfigured(val ruleName: String)

@EventType
data class ValidationRemoved(val placeholder: Boolean = true)

data class SliceWithMultipleNested(
    val name: String = "",
    val command: CommandItemWithMultipleNested? = null,
    val validation: ValidationConfigWithMultipleNested? = null
)

data class CommandItemWithMultipleNested(
    val name: String = "",
    val schema: String = ""
)

data class ValidationConfigWithMultipleNested(
    val ruleName: String = ""
)

class SliceProjectionWithMultipleNested : IProjectionFor<SliceWithMultipleNested> {
    override fun define(builder: IProjectionBuilderFor<SliceWithMultipleNested>) {
        builder
            .from(SliceCreated::class)
            .nested(SliceWithMultipleNested::command, CommandItemWithMultipleNested::class) { nested ->
                nested
                    .from(CommandSet::class)
                    .clearWith(CommandCleared::class)
            }
            .nested(SliceWithMultipleNested::validation, ValidationConfigWithMultipleNested::class) { nested ->
                nested
                    .from(ValidationConfigured::class)
                    .clearWith(ValidationRemoved::class)
            }
    }
}
```
