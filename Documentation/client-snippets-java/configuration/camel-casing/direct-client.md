```java
import io.cratis.chronicle.ChronicleOptions;
import io.cratis.chronicle.java.BlockingChronicleClient;

class CamelCasingDirectClient {
    static BlockingChronicleClient connect(String connectionString) {
        var options = ChronicleOptions.fromConnectionString(connectionString)
            .withReadModelNamingPolicy(readModel -> {
                String name = readModel.getSimpleName();
                return Character.toLowerCase(name.charAt(0)) + name.substring(1);
            });
        // This names the storage container, not the read model ID or its properties.
        return BlockingChronicleClient.connect(options);
    }
}
```
