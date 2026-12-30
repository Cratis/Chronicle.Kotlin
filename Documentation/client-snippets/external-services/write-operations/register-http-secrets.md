```kotlin
import io.cratis.chronicle.EventStore

suspend fun registerOrdersWithSecrets(store: EventStore, apiKey: String, clientSecret: String, customerId: String, customerToken: String) {
    // Store the secrets first: registering a service that names a secret that is not stored is refused.
    store.secrets.set("orders-api-key", apiKey)
    store.secrets.set("orders-client-secret", clientSecret)
    store.secrets.set("customer-$customerId-token", customerToken)

    store.externalServices.register("OrdersApi") { builder ->
        builder
            .http("https://orders.example.com")
            .allowWrites()
            .httpPutUpsert("PutOrder", "/orders/{key}") {
                // The header value comes from the stored secret when the request is built.
                it.withSecretHeader("X-Api-Key", "orders-api-key")
                    // {key} is the key of the instance, so every order is written with its own customer's token.
                    .withSecretHeader("X-Customer-Token", "customer-{key}-token")
                    // A body property takes its value from a secret the same way.
                    .withSecretValue("client_secret", "orders-client-secret")
            }
            .httpDeleteRemove("DeleteOrder", "/orders/{key}") {
                it.withoutBody().withSecretHeader("X-Api-Key", "orders-api-key")
            }
    }
}
```
