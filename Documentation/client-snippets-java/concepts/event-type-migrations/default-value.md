```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "order-shipped", generation = 2)
record OrderShipped(String trackingNumber, int retryCount, String description) {
}

@EventType(id = "order-shipped", generation = 1)
record OrderShippedV1(String trackingNumber) {
}

class MigrationsDefaultValueOrderShippedMigration
        extends EventTypeMigration<OrderShipped, OrderShippedV1> {
    MigrationsDefaultValueOrderShippedMigration() {
        super(OrderShipped.class, OrderShippedV1.class);
    }

    @Override
    public void upcast(
            EventTypeMigrationBuilder<OrderShipped, OrderShippedV1> builder) {
        builder
            .defaultValue("retryCount", 42)
            .defaultValue("description", "default string");
    }

    @Override
    public void downcast(
            EventTypeMigrationBuilder<OrderShippedV1, OrderShipped> builder) {
        // retryCount and description did not exist in generation 1 — nothing to map back
    }
}
```
