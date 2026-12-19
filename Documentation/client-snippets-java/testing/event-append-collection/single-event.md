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
import static org.junit.jupiter.api.Assertions.assertTrue;

@EventType
record AppendCollectionItemRegistered(String name) {}

class WhenCollectingASingleAppend {
    @Test
    void collectsTheEventAndItsResult() throws Exception {
        var log = new EventScenario("testing", "default").getEventLog();
        var event = new AppendCollectionItemRegistered("Widget");
        var nextAppend = new CompletableFuture<List<AppendedEventWithResult>>();
        try (var scope = new AppendCollectionScope(log, nextAppend::complete)) {
            new BlockingEventSequence(log).append("item-1", event);

            var batch = nextAppend.get(5, TimeUnit.SECONDS);
            assertEquals(1, batch.size());
            var recorded = batch.get(0);
            assertEquals(event, recorded.getEvent());
            assertTrue(recorded.getResult().isSuccess());
            assertEquals(0L, recorded.getResult().getSequenceNumberValue());
        }
    }
}
```
