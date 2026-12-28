```java
import io.cratis.chronicle.EventStore;

import io.cratis.chronicle.java.ExternalServicesServiceJavaBridge;

class ExternalServicesWriteOperationsRegisterGrpc {
    void registerCustomersGrpcService(EventStore store) {
        ExternalServicesServiceJavaBridge.register(store.getExternalServices(), "customers-grpc", builder -> {
            builder
                .grpc("https://customers.example.com")
                .allowWrites()
                .grpcUpsert("PutCustomer", "customers.Customers/Put", "id", "customer")
                .grpcRemove("DeleteCustomer", "customers.Customers/Delete", "id")
                .grpcRead("GetCustomer", "customers.Customers/Get", "id");
        });
    }
}
```
