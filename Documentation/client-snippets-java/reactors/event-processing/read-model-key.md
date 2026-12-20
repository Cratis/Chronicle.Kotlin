```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.java.BlockingReadModels;
import io.cratis.chronicle.observation.Reactor;
import io.cratis.chronicle.projections.FromEvent;
import io.cratis.chronicle.readModels.ReadModel;
import java.util.function.Consumer;

public class ReactorReadModelKey {
    @EventType
    public record OrderPlaced(String customerId) {}

    @EventType
    public record OrderLineAdded(String orderId) {}

    @ReadModel
    @FromEvent(eventType = OrderPlaced.class)
    public record Order(String customerId) {}

    @Reactor
    public static class OrderLineProcessingReactor {
        private final BlockingReadModels readModels;
        private final Consumer<Order> processLine;

        public OrderLineProcessingReactor(BlockingReadModels readModels, Consumer<Order> processLine) {
            this.readModels = readModels;
            this.processLine = processLine;
        }

        public void orderLineAdded(OrderLineAdded event) {
            // Look up the order explicitly: the line has a different event source ID.
            var order = readModels.getInstanceByKey(Order.class, event.orderId());
            if (order == null) {
                throw new IllegalStateException("The order has not been projected yet");
            }
            processLine.accept(order);
        }
    }
}
```
