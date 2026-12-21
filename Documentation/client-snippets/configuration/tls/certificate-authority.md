```kotlin
import io.cratis.chronicle.ChronicleOptions

fun optionsWithCertificateAuthority(): ChronicleOptions =
    ChronicleOptions.fromConnectionString(
        "chronicle://my-server:35000?skipTlsValidation=false&caCertificatePath=/certs/ca.pem")
```
