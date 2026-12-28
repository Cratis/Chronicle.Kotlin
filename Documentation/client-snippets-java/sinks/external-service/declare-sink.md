```java
import io.cratis.chronicle.sinks.ExternalServiceSink;

@ExternalServiceSink(
    service = "customers-api",
    upsert = "PutCustomer",
    read = "GetCustomer",
    remove = "DeleteCustomer"
)
record Customer(String id, String name) {}
```
