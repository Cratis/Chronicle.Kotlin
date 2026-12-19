```java
import io.cratis.chronicle.eventSequences.AppendedEventWithResult;
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.java.EventLogJavaBridge;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppendCollectionViolationSpec {
    // Use the registered constraint and reactor, with the same kernel-backed log as the reactor.
    static void assertFollowUpViolation(IEventLog log) throws Exception {
        var existingSource = UUID.randomUUID().toString();
        var newSource = UUID.randomUUID().toString();
        var uniqueValue = UUID.randomUUID().toString();
        var followUp = new AppendCollectionUniqueValueReactor.AppendCollectionUniqueValueFollowUp(uniqueValue);
        assertTrue(EventLogJavaBridge.append(log, existingSource, followUp, null).isSuccess());

        var attempted = new CompletableFuture<AppendedEventWithResult>();
        try (var scope = new AppendCollectionScope(log, batch -> {
            for (var entry : batch) {
                if (newSource.equals(entry.getContext().getEventSourceId()) && followUp.equals(entry.getEvent())) {
                    attempted.complete(entry);
                }
            }
        })) {
            var event = new AppendCollectionUniqueValueReactor.AppendCollectionUniqueValueRecorded(uniqueValue);
            assertTrue(EventLogJavaBridge.append(log, newSource, event, null).isSuccess());

            var recorded = attempted.get(5, TimeUnit.SECONDS);
            assertEquals(followUp, recorded.getEvent());
            assertFalse(recorded.getResult().isSuccess());
            assertTrue(recorded.getResult().getConstraintViolations().stream()
                .anyMatch(violation -> "AppendCollectionUniqueFollowUpValue".equals(violation.getConstraintId())));
        }
    }
}
```
