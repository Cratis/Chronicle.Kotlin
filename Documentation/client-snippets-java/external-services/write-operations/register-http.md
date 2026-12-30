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
                .httpPutUpsert("PutCustomer", "/customers/{key}", operation -> {
                    operation.withHeader("X-Source", "chronicle");
                    return Unit.INSTANCE;
                })
                .httpDeleteRemove("DeleteCustomer", "/customers/{key}", operation -> {
                    operation.withoutBody();
                    return Unit.INSTANCE;
                })
                .httpGetRead("GetCustomer", "/customers/{key}", operation -> Unit.INSTANCE);
        });
    }
}
```
