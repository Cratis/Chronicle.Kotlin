```kotlin
import io.cratis.chronicle.sinks.ExternalServiceSink

@ExternalServiceSink(
    service = "customers-api",
    upsert = "PutCustomer",
    read = "GetCustomer",
    remove = "DeleteCustomer",
)
data class Customer(val id: String, val name: String)
```
