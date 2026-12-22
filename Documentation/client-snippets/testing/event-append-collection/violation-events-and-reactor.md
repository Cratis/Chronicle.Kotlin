```kotlin
import io.cratis.chronicle.constraints.Constraint
import io.cratis.chronicle.constraints.IConstraint
import io.cratis.chronicle.constraints.IConstraintBuilder
import io.cratis.chronicle.eventSequences.IEventLog
import io.cratis.chronicle.events.EventContext
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.observation.Reactor

@EventType
data class ValueSubmitted(val uniqueValue: String)

@EventType
data class ValueClaimed(val uniqueValue: String)

@Constraint(id = "AppendCollectionUniqueFollowUpValue")
class AppendCollectionUniqueValueConstraint : IConstraint {
    override fun define(builder: IConstraintBuilder) {
        builder.unique { it.on(ValueClaimed::class, ValueClaimed::uniqueValue) }
    }
}

@Reactor
class AppendCollectionUniqueValueReactor(private val eventLog: IEventLog) {
    suspend fun onUniqueValueRecorded(event: ValueSubmitted, context: EventContext) {
        eventLog.append(context.eventSourceId, ValueClaimed(event.uniqueValue))
    }
}
```
