```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.java.ExternalServicesServiceJavaBridge;
import io.cratis.chronicle.java.SecretsJavaBridge;
import io.cratis.chronicle.secrets.SecretStoreScope;
import kotlin.Unit;

class ExternalServicesWriteOperationsRegisterHttpSecrets {
    void registerOrdersWithSecrets(EventStore store, String apiKey, String clientSecret, String customerId, String customerToken) {
        // Store the secrets first: registering a service that names a secret that is not stored is refused.
        SecretsJavaBridge.set(store.getSecrets(), "orders-api-key", apiKey, SecretStoreScope.EventStore);
        SecretsJavaBridge.set(store.getSecrets(), "orders-client-secret", clientSecret, SecretStoreScope.EventStore);
        SecretsJavaBridge.set(store.getSecrets(), "customer-" + customerId + "-token", customerToken, SecretStoreScope.EventStore);

        ExternalServicesServiceJavaBridge.register(store.getExternalServices(), "OrdersApi", builder -> {
            builder
                .http("https://orders.example.com")
                .allowWrites()
                .httpPutUpsert("PutOrder", "/orders/{key}", operation -> {
                    // The header value comes from the stored secret when the request is built.
                    operation.withSecretHeader("X-Api-Key", "orders-api-key");
                    // {key} is the key of the instance, so every order is written with its own customer's token.
                    operation.withSecretHeader("X-Customer-Token", "customer-{key}-token");
                    // A body property takes its value from a secret the same way.
                    operation.withSecretValue("client_secret", "orders-client-secret");
                    return Unit.INSTANCE;
                })
                .httpDeleteRemove("DeleteOrder", "/orders/{key}", operation -> {
                    operation.withoutBody();
                    operation.withSecretHeader("X-Api-Key", "orders-api-key");
                    return Unit.INSTANCE;
                });
        });
    }
}
```
