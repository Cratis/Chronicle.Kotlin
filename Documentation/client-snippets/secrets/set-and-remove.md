```kotlin
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.secrets.SecretStoreScope

suspend fun manageSecrets(store: EventStore, apiKey: String, tenantApiKey: String, token: String) {
    // A secret of the event store: every namespace of it sees the secret.
    store.secrets.set("orders-api-key", apiKey)

    // A secret of one namespace, the namespace of the event store the client uses, takes precedence over one of the event store.
    store.secrets.set("orders-api-key", tenantApiKey, SecretStoreScope.Namespace)

    // A global secret is visible to every event store, so only an administrator can set it.
    store.secrets.set("shared-webhook-token", token, SecretStoreScope.Global)

    // Only names and scopes come back; there is no way to read a value.
    for (secret in store.secrets.list()) {
        println("${secret.name} (${secret.scope})")
    }

    val removed = store.secrets.remove("orders-api-key", SecretStoreScope.Namespace)
}
```
