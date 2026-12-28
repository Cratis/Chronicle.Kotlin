```kotlin
import io.cratis.chronicle.EventStore

suspend fun registerCustomersGrpcService(store: EventStore) {
    store.externalServices.register("customers-grpc") { builder ->
        builder
            .grpc("https://customers.example.com")
            .allowWrites()
            .grpcUpsert("PutCustomer", "customers.Customers/Put", keyField = "id", bodyField = "customer")
            .grpcRemove("DeleteCustomer", "customers.Customers/Delete", keyField = "id")
            .grpcRead("GetCustomer", "customers.Customers/Get", keyField = "id")
    }
}
```
