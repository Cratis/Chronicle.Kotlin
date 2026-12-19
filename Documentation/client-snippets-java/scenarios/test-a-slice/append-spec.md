```java
import io.cratis.chronicle.concepts.EventSourceId;
import io.cratis.chronicle.constraints.Unique;
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.BlockingEventSequence;
import io.cratis.chronicle.testing.EventScenario;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TestSliceAppendSpec {
    record TestSliceBookId(String value) implements EventSourceId {
        static TestSliceBookId newId() {
            return new TestSliceBookId(UUID.randomUUID().toString());
        }
    }

    @EventType
    record TestSliceBookAdded(String title, @Unique(id = "TestSliceUniqueIsbn") String isbn) {}

    @Test
    void addingABookSucceeds() {
        var scenario = new EventScenario("testing", "default");
        var eventLog = new BlockingEventSequence(scenario.getEventLog());

        var result = eventLog.append(TestSliceBookId.newId(),
            new TestSliceBookAdded("The Pragmatic Programmer", "978-0135957059"));

        assertTrue(result.isSuccess());
    }
}
```
