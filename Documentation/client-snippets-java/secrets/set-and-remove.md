```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.java.SecretsJavaBridge;
import io.cratis.chronicle.secrets.SecretDescription;
import io.cratis.chronicle.secrets.SecretStoreScope;

class SecretsSetAndRemove {
    void manageSecrets(EventStore store, String apiKey, String tenantApiKey, String token) {
        // A secret of the event store: every namespace of it sees the secret.
        SecretsJavaBridge.set(store.getSecrets(), "orders-api-key", apiKey, SecretStoreScope.EventStore);

        // A secret of one namespace, the namespace of the event store the client uses, takes precedence over one of the event store.
        SecretsJavaBridge.set(store.getSecrets(), "orders-api-key", tenantApiKey, SecretStoreScope.Namespace);

        // A global secret is visible to every event store, so only an administrator can set it.
        SecretsJavaBridge.set(store.getSecrets(), "shared-webhook-token", token, SecretStoreScope.Global);

        // Only names and scopes come back; there is no way to read a value.
        for (SecretDescription secret : SecretsJavaBridge.list(store.getSecrets())) {
            System.out.println(secret.getName() + " (" + secret.getScope() + ")");
        }

        boolean removed = SecretsJavaBridge.remove(store.getSecrets(), "orders-api-key", SecretStoreScope.Namespace);
    }
}
```
