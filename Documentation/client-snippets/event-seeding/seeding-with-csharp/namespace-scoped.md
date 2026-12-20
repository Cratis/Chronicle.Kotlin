```kotlin
// Requires io.cratis:chronicle 6.5.0 or later.
import io.cratis.chronicle.events.EventType
import io.cratis.chronicle.seeding.ICanSeedEvents
import io.cratis.chronicle.seeding.IEventSeedingBuilder
import io.cratis.chronicle.seeding.Seeder

@EventType
data class ProductCreated(val name: String, val price: Double)

@EventType
data class OrganizationCreated(val name: String)

@EventType
data class BillingSetUp(val billingEmail: String)

@Seeder
class EvtSeedingTenantSeeding : ICanSeedEvents {
    override fun seed(builder: IEventSeedingBuilder) {
        // Unscoped seed data is sent as global seed data and lands in the namespaces the
        // event store has. For a namespace created later, scope the data with forNamespace.
        builder.forEventType(
            ProductCreated::class,
            "product-1",
            listOf(ProductCreated("Laptop", 1299.00))
        )

        // Namespace-scoped seed data - applied only to the "acme" namespace
        builder.forNamespace("acme")
            .forEventType(
                UserRegistered::class,
                "user-1",
                listOf(UserRegistered("admin@acme.com", "Acme Admin"))
            )

        // A second namespace with different seed data
        builder.forNamespace("contoso")
            .forEventType(
                UserRegistered::class,
                "user-1",
                listOf(UserRegistered("admin@contoso.com", "Contoso Admin"))
            )
            .forEventSource(
                "org-1",
                listOf(
                    OrganizationCreated("Contoso"),
                    BillingSetUp("contoso@billing.com")
                )
            )
    }
}
```
