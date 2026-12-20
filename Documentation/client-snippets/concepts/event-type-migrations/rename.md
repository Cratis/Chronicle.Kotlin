```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "payment-processed", generation = 2)
data class PaymentProcessed(val amount: Double)

@EventType(id = "payment-processed", generation = 1)
data class PaymentProcessedV1(val oldAmount: Double)

class MigrationsRenamePaymentProcessedMigration :
    EventTypeMigration<PaymentProcessed, PaymentProcessedV1>(
        PaymentProcessed::class,
        PaymentProcessedV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<PaymentProcessed, PaymentProcessedV1>) {
        builder.renamedFrom(PaymentProcessed::amount, PaymentProcessedV1::oldAmount)
    }

    override fun downcast(builder: EventTypeMigrationBuilder<PaymentProcessedV1, PaymentProcessed>) {
        builder.renamedFrom(PaymentProcessedV1::oldAmount, PaymentProcessed::amount)
    }
}
```
