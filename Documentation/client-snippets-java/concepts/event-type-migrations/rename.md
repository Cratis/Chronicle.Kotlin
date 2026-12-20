```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "payment-processed", generation = 2)
record PaymentProcessed(double amount) {
}

@EventType(id = "payment-processed", generation = 1)
record PaymentProcessedV1(double oldAmount) {
}

class MigrationsRenamePaymentProcessedMigration
        extends EventTypeMigration<PaymentProcessed, PaymentProcessedV1> {
    MigrationsRenamePaymentProcessedMigration() {
        super(PaymentProcessed.class, PaymentProcessedV1.class);
    }

    @Override
    public void upcast(
            EventTypeMigrationBuilder<PaymentProcessed, PaymentProcessedV1> builder) {
        builder.renamedFrom("amount", "oldAmount");
    }

    @Override
    public void downcast(
            EventTypeMigrationBuilder<PaymentProcessedV1, PaymentProcessed> builder) {
        builder.renamedFrom("oldAmount", "amount");
    }
}
```
