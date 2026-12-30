```java
import io.cratis.chronicle.EventStore;

import io.cratis.chronicle.java.ExternalServicesServiceJavaBridge;
import kotlin.Unit;

class ExternalServicesWriteOperationsRegisterHttpIdempotency {
    void registerOrdersHttpService(EventStore store) {
        ExternalServicesServiceJavaBridge.register(store.getExternalServices(), "orders-api", builder -> {
            builder
                .http("https://orders.example.com")
                .allowWrites()
                // A POST is not idempotent by its verb; the service honors the Idempotency-Key header, so say so.
                .httpPostUpsert("CreateOrder", "/orders/{key}", operation -> {
                    operation.idempotent();
                    return Unit.INSTANCE;
                })
                // A DELETE is idempotent by its verb; this service appends to an audit trail, so it is not.
                .httpDeleteRemove("CancelOrder", "/orders/{key}", operation -> {
                    operation.notIdempotent();
                    return Unit.INSTANCE;
                })
                .httpGetRead("GetOrder", "/orders/{key}", operation -> Unit.INSTANCE);
        });
    }
}
```
