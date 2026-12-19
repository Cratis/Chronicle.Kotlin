```kotlin
import io.cratis.chronicle.ChronicleClient
import io.cratis.chronicle.ChronicleOptions
import io.cratis.chronicle.connection.ChronicleConnectionString
import io.cratis.chronicle.connection.ChronicleServerAddress

fun createTlsClient(certificatePath: String, certificatePassword: String): ChronicleClient {
    val options = ChronicleOptions(
        connectionString = ChronicleConnectionString(
            addresses = listOf(ChronicleServerAddress("localhost", 35000)),
            skipTlsValidation = false,
            certificatePath = certificatePath,
            certificatePassword = certificatePassword
        )
    )
    return ChronicleClient(options)
}
```
