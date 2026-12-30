```java
import io.cratis.chronicle.sinks.ExternalServiceReplay;
import io.cratis.chronicle.sinks.ExternalServiceSink;

@ExternalServiceSink(
    service = "customers-api",
    upsert = "PutCustomer",
    read = "GetCustomer",
    remove = "DeleteCustomer",
    replay = ExternalServiceReplay.Allowed
)
record CustomerReplayable(String id, String name) {}
```
