```java
import io.cratis.chronicle.constraints.Constraint;
import io.cratis.chronicle.constraints.IConstraint;
import io.cratis.chronicle.constraints.IConstraintBuilder;
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.EventLogJavaBridge;
import io.cratis.chronicle.java.UniqueConstraintBuilderJavaBridge;
import io.cratis.chronicle.observation.Reactor;

@Reactor
public class AppendCollectionUniqueValueReactor {
    @EventType
    public record AppendCollectionUniqueValueRecorded(String uniqueValue) {}

    @EventType
    public record AppendCollectionUniqueValueFollowUp(String uniqueValue) {}

    @Constraint(id = "AppendCollectionUniqueFollowUpValue")
    public static class UniqueValueFollowUpConstraint implements IConstraint {
        @Override
        public void define(IConstraintBuilder builder) {
            builder.unique(unique -> {
                UniqueConstraintBuilderJavaBridge.on(unique, AppendCollectionUniqueValueFollowUp.class, "uniqueValue");
            });
        }
    }

    private final IEventLog eventLog;

    public AppendCollectionUniqueValueReactor(IEventLog eventLog) {
        this.eventLog = eventLog;
    }

    public void onUniqueValueRecorded(AppendCollectionUniqueValueRecorded event, EventContext context) {
        EventLogJavaBridge.append(eventLog, context.getEventSourceId(),
            new AppendCollectionUniqueValueFollowUp(event.uniqueValue()), null);
    }
}
```
