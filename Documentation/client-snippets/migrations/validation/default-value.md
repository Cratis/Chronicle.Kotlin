```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "migrations-validation-order-placed", generation = 1)
data class OrderPlacedV1(val orderId: String)

@EventType(id = "migrations-validation-order-placed", generation = 2)
data class OrderPlacedV2(val orderId: String, val currency: String)

class MigrationsValidationOrderPlacedMigration :
    EventTypeMigration<OrderPlacedV2, OrderPlacedV1>(
        OrderPlacedV2::class,
        OrderPlacedV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<OrderPlacedV2, OrderPlacedV1>) {
        builder.defaultValue(OrderPlacedV2::currency, "USD")
    }
}
```
