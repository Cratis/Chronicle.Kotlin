```java
import io.cratis.chronicle.ChronicleOptions;

class TlsCertificateAuthority {
    ChronicleOptions create() {
        return ChronicleOptions.fromConnectionString(
            "chronicle://my-server:35000?skipTlsValidation=false&caCertificatePath=/certs/ca.pem");
    }
}
```
