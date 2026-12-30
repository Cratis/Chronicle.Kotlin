```java
import io.cratis.chronicle.EventStore;

import io.cratis.chronicle.externalServices.ExternalServiceIdempotency;
import io.cratis.chronicle.java.ExternalServicesServiceJavaBridge;

class ExternalServicesWriteOperationsRegisterGrpc {
    void registerCustomersGrpcService(EventStore store) {
        ExternalServicesServiceJavaBridge.register(store.getExternalServices(), "customers-grpc", builder -> {
            builder
                .grpc("https://customers.example.com")
                .allowWrites()
                .grpcUpsert("PutCustomer", "customers.Customers/Put", "id", ExternalServiceIdempotency.Idempotent, "customer")
                .grpcRemove("DeleteCustomer", "customers.Customers/Delete", "id", ExternalServiceIdempotency.Idempotent)
                .grpcRead("GetCustomer", "customers.Customers/Get", "id");
        });
    }
}
```
