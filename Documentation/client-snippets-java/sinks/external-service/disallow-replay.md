```java
import io.cratis.chronicle.sinks.ExternalServiceReplay;
import io.cratis.chronicle.sinks.ExternalServiceSink;

@ExternalServiceSink(
    service = "customers-api",
    upsert = "PutCustomer",
    read = "GetCustomer",
    replay = ExternalServiceReplay.Disallowed
)
record CustomerSnapshot(String id, String name) {}
```
