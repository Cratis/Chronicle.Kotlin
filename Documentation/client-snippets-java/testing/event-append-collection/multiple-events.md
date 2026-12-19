```java
import io.cratis.chronicle.eventSequences.AppendedEventWithResult;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.BlockingEventSequence;
import io.cratis.chronicle.testing.EventScenario;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@EventType
record AppendCollectionItemRenamed(String name) {}

class WhenCollectingABatchAppend {
    @Test
    void collectsBothEventsInAppendOrder() throws Exception {
        var log = new EventScenario("testing", "default").getEventLog();
        var registered = new AppendCollectionItemRegistered("Widget");
        var renamed = new AppendCollectionItemRenamed("New name");
        var nextAppend = new CompletableFuture<List<AppendedEventWithResult>>();
        try (var scope = new AppendCollectionScope(log, nextAppend::complete)) {
            new BlockingEventSequence(log).appendMany("item-1", List.of(registered, renamed));

            var batch = nextAppend.get(5, TimeUnit.SECONDS);
            assertEquals(List.of(registered, renamed), batch.stream().map(AppendedEventWithResult::getEvent).toList());
        }
    }
}
```
