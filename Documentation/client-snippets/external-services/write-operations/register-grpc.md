```kotlin
import io.cratis.chronicle.EventStore
import io.cratis.chronicle.externalServices.ExternalServiceIdempotency

suspend fun registerCustomersGrpcService(store: EventStore) {
    store.externalServices.register("customers-grpc") { builder ->
        builder
            .grpc("https://customers.example.com")
            .allowWrites()
            .grpcUpsert(
                "PutCustomer", "customers.Customers/Put", keyField = "id",
                idempotency = ExternalServiceIdempotency.Idempotent, bodyField = "customer"
            )
            .grpcRemove(
                "DeleteCustomer", "customers.Customers/Delete", keyField = "id",
                idempotency = ExternalServiceIdempotency.Idempotent
            )
            .grpcRead("GetCustomer", "customers.Customers/Get", keyField = "id")
    }
}
```
