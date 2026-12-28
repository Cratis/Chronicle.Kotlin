```java
import io.cratis.chronicle.EventStore;

import io.cratis.chronicle.java.ExternalServicesServiceJavaBridge;
import kotlin.Unit;

class ExternalServicesWriteOperationsRegisterHttp {
    void registerCustomersHttpService(EventStore store) {
        ExternalServicesServiceJavaBridge.register(store.getExternalServices(), "customers-api", builder -> {
            builder
                .http("https://customers.example.com/api")
                .allowWrites()
                .httpUpsert("PutCustomer", "PUT", "/customers/{key}", operation -> {
                    operation.withHeader("X-Source", "chronicle");
                    return Unit.INSTANCE;
                })
                .httpRemove("DeleteCustomer", "DELETE", "/customers/{key}", operation -> {
                    operation.withoutBody();
                    return Unit.INSTANCE;
                })
                .httpRead("GetCustomer", "GET", "/customers/{key}", operation -> Unit.INSTANCE);
        });
    }
}
```
