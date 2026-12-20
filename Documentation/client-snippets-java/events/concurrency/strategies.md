```java
import io.cratis.chronicle.eventSequences.AppendResult;
import io.cratis.chronicle.eventSequences.concurrency.ConcurrencyScopeBuilder;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.AppendOptionsBuilder;
import io.cratis.chronicle.java.BlockingEventSequence;
import io.cratis.chronicle.java.ConcurrencyScopeBuilderJavaBridge;

class EventsConcurrencyStrategies {
    @EventType
    public record AccountRenamed(String newName) {}

    static AppendResult renameAccount(BlockingEventSequence eventLog, String accountId, String newName, long expected) {
        // The caller passes the source revision it used to decide on the rename, not a fresh tail.
        // The Java blocking API represents an unavailable sequence number as -1.
        if (expected == -1L) {
            throw new IllegalArgumentException("Account does not exist");
        }
        var scope = ConcurrencyScopeBuilderJavaBridge
            .withSequenceNumber(new ConcurrencyScopeBuilder(), expected)
            .withEventSourceId()
            .build();
        var options = new AppendOptionsBuilder().concurrencyScope(scope).build();
        return eventLog.append(accountId, new AccountRenamed(newName), options);
    }
}
```
