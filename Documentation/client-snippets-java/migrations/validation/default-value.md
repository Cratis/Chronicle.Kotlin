```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "migrations-validation-order-placed", generation = 1)
record OrderPlacedV1(String orderId) {
}

@EventType(id = "migrations-validation-order-placed", generation = 2)
record OrderPlacedV2(String orderId, String currency) {
}

class MigrationsValidationOrderPlacedMigration
        extends EventTypeMigration<OrderPlacedV2, OrderPlacedV1> {
    MigrationsValidationOrderPlacedMigration() {
        super(OrderPlacedV2.class, OrderPlacedV1.class);
    }

    @Override
    public void upcast(
            EventTypeMigrationBuilder<OrderPlacedV2, OrderPlacedV1> builder) {
        builder.defaultValue("currency", "USD");
    }
}
```
