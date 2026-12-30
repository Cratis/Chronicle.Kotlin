```kotlin
import io.cratis.chronicle.EventStore

suspend fun registerCustomersHttpService(store: EventStore) {
    store.externalServices.register("customers-api") { builder ->
        builder
            .http("https://customers.example.com/api")
            .allowWrites()
            .httpPutUpsert("PutCustomer", "/customers/{key}") { it.withHeader("X-Source", "chronicle") }
            .httpDeleteRemove("DeleteCustomer", "/customers/{key}") { it.withoutBody() }
            .httpGetRead("GetCustomer", "/customers/{key}")
    }
}
```
