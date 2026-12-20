```java
import io.cratis.chronicle.events.EventType;
import io.cratis.chronicle.events.migrations.EventTypeMigration;
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder;

@EventType(id = "dotnet-client-customer-registered", generation = 2)
record CustomerRegistered(String email) {
}

@EventType(id = "dotnet-client-customer-registered", generation = 1)
record CustomerRegisteredV1(String emailAddress) {
}

class MigrationsDotnetClientRenamedFromCustomerRegisteredMigration
        extends EventTypeMigration<CustomerRegistered,
                                   CustomerRegisteredV1> {
    MigrationsDotnetClientRenamedFromCustomerRegisteredMigration() {
        super(CustomerRegistered.class,
              CustomerRegisteredV1.class);
    }

    @Override
    public void upcast(EventTypeMigrationBuilder<CustomerRegistered,
                                                 CustomerRegisteredV1> builder) {
        builder.renamedFrom("email", "emailAddress");
    }

    @Override
    public void downcast(EventTypeMigrationBuilder<CustomerRegisteredV1,
                                                   CustomerRegistered> builder) {
        builder.renamedFrom("emailAddress", "email");
    }
}
```
