```kotlin
import io.cratis.chronicle.sinks.ExternalServiceReplay
import io.cratis.chronicle.sinks.ExternalServiceSink

@ExternalServiceSink(
    service = "customers-api",
    upsert = "PutCustomer",
    read = "GetCustomer",
    remove = "DeleteCustomer",
    replay = ExternalServiceReplay.Allowed,
)
data class CustomerReplayable(val id: String, val name: String)
```
