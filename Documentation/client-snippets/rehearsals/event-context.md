```kotlin
import io.cratis.chronicle.events.EventContext

class RehearsalsSampleEventContext {
    fun describe(context: EventContext): String {
        val branch = context.branch
        val rehearsal = context.rehearsal
        return when {
            branch != null -> "branch ${branch.name}/${branch.id}"
            rehearsal != null -> "rehearsal $rehearsal"
            else -> "production"
        }
    }
}
```
