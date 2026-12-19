```java
import io.cratis.chronicle.eventSequences.AppendedEventWithResult;
import io.cratis.chronicle.eventSequences.IEventLog;
import io.cratis.chronicle.java.EventLogJavaBridge;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppendCollectionShipmentSpec {
    // Use the same kernel-backed log injected into the registered, running shipment reactor.
    static void assertShipmentAppend(IEventLog log) throws Exception {
        var orderId = UUID.randomUUID().toString();
        var placed = new CompletableFuture<AppendedEventWithResult>();
        var scheduled = new CompletableFuture<AppendedEventWithResult>();
        var order = new AppendCollectionShipmentReactor.AppendCollectionOrderPlaced(orderId);
        var shipment = new AppendCollectionShipmentReactor.AppendCollectionShipmentScheduled(orderId);
        try (var scope = new AppendCollectionScope(log, batch -> {
            for (var entry : batch) {
                if (!orderId.equals(entry.getContext().getEventSourceId())) continue;
                if (order.equals(entry.getEvent())) placed.complete(entry);
                if (shipment.equals(entry.getEvent())) scheduled.complete(entry);
            }
        })) {
            assertTrue(EventLogJavaBridge.append(log, orderId, order, null).isSuccess());
            assertEquals(order, placed.get(5, TimeUnit.SECONDS).getEvent());
            var recorded = scheduled.get(5, TimeUnit.SECONDS);
            assertEquals(shipment, recorded.getEvent());
            assertTrue(recorded.getResult().isSuccess());
        }
    }
}
```
