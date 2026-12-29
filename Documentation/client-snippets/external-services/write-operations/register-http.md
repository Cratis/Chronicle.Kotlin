```kotlin
import io.cratis.chronicle.EventStore

suspend fun registerCustomersHttpService(store: EventStore) {
    store.externalServices.register("customers-api") { builder ->
        builder
            .http("https://customers.example.com/api")
            .allowWrites()
            .httpUpsert("PutCustomer", "PUT", "/customers/{key}") { it.withHeader("X-Source", "chronicle") }
            .httpRemove("DeleteCustomer", "DELETE", "/customers/{key}") { it.withoutBody() }
            .httpRead("GetCustomer", "GET", "/customers/{key}")
    }
}
```
