```java
import io.cratis.chronicle.EventStore;
import io.cratis.chronicle.java.ExternalServicesServiceJavaBridge;

class ExternalServicesManagedIdentity {
    void registerManagedIdentityServices(EventStore store) {
        // The kernel acquires the token with its own identity, for the scope the operator approved.
        ExternalServicesServiceJavaBridge.register(store.getExternalServices(), "OrdersApi", builder -> {
            builder
                .http("https://orders.example.com")
                .withManagedIdentity("api://<orders-application-id>/.default", "");
        });

        // A user-assigned identity names its client id.
        ExternalServicesServiceJavaBridge.register(store.getExternalServices(), "BillingApi", builder -> {
            builder
                .http("https://billing.example.com")
                .withManagedIdentity("api://<billing-application-id>/.default", "<managed-identity-client-id>");
        });
    }
}
```
