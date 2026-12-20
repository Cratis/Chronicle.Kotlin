```kotlin
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.events.migrations.EventTypeMigration
import io.cratis.chronicle.events.migrations.EventTypeMigrationBuilder

@EventType(id = "dotnet-client-customer-registered", generation = 2)
data class CustomerRegistered(val email: String)

@EventType(id = "dotnet-client-customer-registered", generation = 1)
data class CustomerRegisteredV1(val emailAddress: String)

class MigrationsDotnetClientRenamedFromCustomerRegisteredMigration :
    EventTypeMigration<CustomerRegistered, CustomerRegisteredV1>(
        CustomerRegistered::class,
        CustomerRegisteredV1::class
    ) {
    override fun upcast(builder: EventTypeMigrationBuilder<CustomerRegistered, CustomerRegisteredV1>) {
        builder.renamedFrom(CustomerRegistered::email, CustomerRegisteredV1::emailAddress)
    }

    override fun downcast(builder: EventTypeMigrationBuilder<CustomerRegisteredV1, CustomerRegistered>) {
        builder.renamedFrom(CustomerRegisteredV1::emailAddress, CustomerRegistered::email)
    }
}
```
