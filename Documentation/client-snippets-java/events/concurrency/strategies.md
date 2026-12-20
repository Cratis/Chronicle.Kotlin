```java
import io.cratis.chronicle.eventSequences.AppendResult;
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScopeBuilder;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.AppendOptionsBuilder;
import io.cratis.chronicle.java.BlockingEventSequence;
import io.cratis.chronicle.java.ConcurrencyScopeBuilderJavaBridge;

class EventsConcurrencyStrategies {
    @EventType
    public record ConcurrencyStrategyAccountNameChanged(String newName) {}

    static AppendResult updateAccount(BlockingEventSequence eventLog, String accountId, String newName) {
        // For an existing account, read and apply the source tail explicitly.
        long expected = eventLog.getTailSequenceNumber(accountId);
        var scope = ConcurrencyScopeBuilderJavaBridge
            .withSequenceNumber(new ConcurrencyScopeBuilder(), expected)
            .withEventSourceId()
            .build();
        var options = new AppendOptionsBuilder().concurrencyScope(scope).build();
        return eventLog.append(accountId, new ConcurrencyStrategyAccountNameChanged(newName), options);
    }
}
```
