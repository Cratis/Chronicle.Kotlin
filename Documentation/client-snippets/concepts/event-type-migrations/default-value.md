```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "order-shipped", generation = 2)
data class OrderShipped(val trackingNumber: String, val retryCount: Int, val description: String)

@EventType(id = "order-shipped", generation = 1)
data class OrderShippedV1(val trackingNumber: String)

class MigrationsDefaultValueOrderShippedMigration :
    EventTypeMigration<OrderShipped, OrderShippedV1>(
        OrderShipped::class,
        OrderShippedV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<OrderShipped, OrderShippedV1>) {
        builder
            .defaultValue(OrderShipped::retryCount, 42)
            .defaultValue(OrderShipped::description, "default string")
    }

    override fun downcast(builder: EventTypeMigrationBuilder<OrderShippedV1, OrderShipped>) {
        // retryCount and description did not exist in generation 1 — nothing to map back
    }
}
```
