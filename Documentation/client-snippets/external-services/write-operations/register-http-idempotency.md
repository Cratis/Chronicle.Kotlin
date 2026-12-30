```kotlin
import io.cratis.chronicle.EventStore

suspend fun registerOrdersHttpService(store: EventStore) {
    store.externalServices.register("orders-api") { builder ->
        builder
            .http("https://orders.example.com")
            .allowWrites()
            // A POST is not idempotent by its verb; the service honors the Idempotency-Key header, so say so.
            .httpPostUpsert("CreateOrder", "/orders/{key}") { it.idempotent() }
            // A DELETE is idempotent by its verb; this service appends to an audit trail, so it is not.
            .httpDeleteRemove("CancelOrder", "/orders/{key}") { it.notIdempotent() }
            .httpGetRead("GetOrder", "/orders/{key}")
    }
}
```
