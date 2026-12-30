```kotlin
import io.cratis.chronicle.EventStore

suspend fun registerManagedIdentityServices(store: EventStore) {
    // The kernel acquires the token with its own identity, for the scope the operator approved.
    store.externalServices.register("OrdersApi") { builder ->
        builder
            .http("https://orders.example.com")
            .withManagedIdentity("api://<orders-application-id>/.default")
    }

    // A user-assigned identity names its client id.
    store.externalServices.register("BillingApi") { builder ->
        builder
            .http("https://billing.example.com")
            .withManagedIdentity("api://<billing-application-id>/.default", "<managed-identity-client-id>")
    }
}
```
