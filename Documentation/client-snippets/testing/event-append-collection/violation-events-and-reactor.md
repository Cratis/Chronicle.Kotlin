```kotlin
import io.cratis.chronicle.constraints.Constraint
import io.cratis.chronicle.constraints.IConstraint
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class AppendCollectionUniqueValueRecorded(val uniqueValue: String)

@EventType
data class AppendCollectionUniqueValueFollowUp(val uniqueValue: String)

@Constraint(id = "AppendCollectionUniqueFollowUpValue")
class AppendCollectionUniqueValueConstraint : IConstraint {
    override fun define(builder: IConstraintBuilder) {
        builder.unique { it.on(AppendCollectionUniqueValueFollowUp::class, AppendCollectionUniqueValueFollowUp::uniqueValue) }
    }
}

@Reactor
class AppendCollectionUniqueValueReactor(private val eventLog: IEventLog) {
    suspend fun onUniqueValueRecorded(event: AppendCollectionUniqueValueRecorded, context: EventContext) {
        eventLog.append(context.eventSourceId, AppendCollectionUniqueValueFollowUp(event.uniqueValue))
    }
}
```
