```java
import io.cratis.chronicle.ChronicleOptions;
import io.cratis.chronicle.java.BlockingChronicleClient;

class TlsClientOptions {
    static BlockingChronicleClient connect(String connectionString) {
        // Supply certificatePath for the client .pfx file and certificatePassword
        // to unlock it through the connection string from configuration.
        return BlockingChronicleClient.connect(ChronicleOptions.fromConnectionString(connectionString));
    }
}
```
